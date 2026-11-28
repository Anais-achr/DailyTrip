package com.uge.dailytrip.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uge.dailytrip.dto.*;
import com.uge.dailytrip.repository.RestaurantRepository;
import com.uge.dailytrip.util.GeoUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/// ========== ========== ========== ========== ========== ========== ///
/// Service de l'API
/// ========== ========== ========== ========== ========== ========== ///

@Service
public class ApiService {

    @Autowired
    private final RestaurantRepository restaurantRepository;

    @Value("${openroute.api.key:}")
    private String openrouteApiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public ApiService(RestaurantRepository restaurantRepository) {
        Objects.requireNonNull(restaurantRepository);
        this.restaurantRepository = restaurantRepository;
    }

    ///  **Recherche des retaurants**
    public List<DtoRestaurant> searchRestaurants(SearchRestaurant requestRestaurant) {
        Objects.requireNonNull(requestRestaurant);
        return restaurantRepository.searchRestaurants(requestRestaurant);
    }


    /// **Recheche rapide de restaurants**
    public List<DtoRestaurant> searchAny(Area area, int limit) {
        Objects.requireNonNull(area);
        var searchRestaurant = new SearchRestaurant(area, limit , null, null, null, null, null, null, null);
        return restaurantRepository.searchRestaurants(searchRestaurant);
    }

    /// **Retrouve un restaurant par son id**
    /// >Plus d'activité dans la bd
    public DtoRestaurant anyById(String id) {
        Objects.requireNonNull(id);

        var restaurant = restaurantRepository.restaurantById(id);
        if (restaurant != null) {
            return restaurant;
        }
        return null; // plus d'activité dans la bd
    }

    /// **Calcule temps de trajet entre deux points **
    /// >Essaie OpenRouteService Sinon Haversine (vitesse de marche 5 km/h)
    public TravelTimeResponse calculateTravelTime(TravelTimeRequest request) {
        Objects.requireNonNull(request);
        Double minutes = tryOpenRouteService(request);
        if (minutes != null) {
            return new TravelTimeResponse(minutes, "openroute");
        }
        minutes = GeoUtils.calculateTravelTime(
                request.start().latitude(),
                request.start().longitude(),
                request.end().latitude(),
                request.end().longitude()
        );
        return new TravelTimeResponse(minutes, "haversine");
    }

    /// **Essaie d'utiliser OpenRouteService pour le calcul de temps**
    private Double tryOpenRouteService(TravelTimeRequest request) {
        if (openrouteApiKey == null || openrouteApiKey.isBlank()) {
            return null;
        }
        try {
            String startCoords = request.start().longitude() + "," + request.start().latitude();
            String endCoords = request.end().longitude() + "," + request.end().latitude();
            String url = "https://api.openrouteservice.org/v2/directions/foot-walking" +
                    "?api_key=" + openrouteApiKey +
                    "&start=" + startCoords +
                    "&end=" + endCoords;

            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return null;
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode features = root.path("features");
            if (!features.isArray() || features.isEmpty()) {
                return null;
            }

            JsonNode properties = features.get(0).path("properties");
            JsonNode summary = properties.path("summary");
            double duration = summary.path("duration").asDouble(0);

            if (duration <= 0) {
                return null;
            }
            return duration / 60.0; // conversion secondes -> minutes
        } catch (Exception e) {
            return null;
        }
    }

    // Permet d'obenir la position d'un activité généré par Ai, depuis le nom de l'activité + ville + pays
    public double[] getCoordinateByName(String locationName, String city, String country) {
        Objects.requireNonNull(locationName);
        Objects.requireNonNull(city);
        Objects.requireNonNull(country);

        if (openrouteApiKey == null || openrouteApiKey.isBlank()) {
            throw new RuntimeException("Clé API OpenRouteService non configurée");
        }

        try {
            // Essayer plusieurs variantes de la requête pour améliorer les chances de trouver le lieu
            String[] queryVariants = {
                    locationName + ", " + city + ", " + country,  // Format complet
                    locationName + ", " + city,                    // Sans pays
                    locationName + " " + city + " " + country      // Sans virgules
            };

            for (String fullQuery : queryVariants) {
                try {
                    String encodedQuery = URLEncoder.encode(fullQuery, StandardCharsets.UTF_8);

                    String url = "https://api.openrouteservice.org/geocode/search"
                            + "?api_key=" + openrouteApiKey
                            + "&text=" + encodedQuery;

                    ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);

                    if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                        continue; // Essayer la variante suivante
                    }

                    JsonNode root = objectMapper.readTree(response.getBody());
                    JsonNode features = root.path("features");

                    if (!features.isArray() || features.isEmpty()) {
                        continue; // Essayer la variante suivante
                    }

                    JsonNode geometry = features.get(0).path("geometry");
                    JsonNode coords = geometry.path("coordinates");
                    if (!coords.isArray() || coords.size() < 2) {
                        continue; // Essayer la variante suivante
                    }

                    double lon = coords.get(0).asDouble();
                    double lat = coords.get(1).asDouble();

                    return new double[]{lat, lon};
                } catch (Exception e) {
                    // Continuer avec la variante suivante
                    continue;
                }
            }

            // Si aucune variante n'a fonctionné
            throw new RuntimeException("Aucune localisation trouvée pour : " + locationName + " à " + city + ", " + country);
        } catch (org.springframework.web.client.ResourceAccessException e) {
            throw new RuntimeException("Impossible de contacter OpenRouteService. Vérifiez Internet et la clé API.", e);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la récupération des coordonnées : " + e.getMessage(), e);
        }
    }

    /// Fonction pour récupérer les coordonnées et le pays
    /// Accepte soit un nom de ville, soit des coordonnées (latitude/longitude)
    /// Retourne un GeoLocation avec les coordonnées, le pays et la ville
    public GeoLocation getLocationInfo(String city, Double latitude, Double longitude) {
        if (openrouteApiKey == null || openrouteApiKey.isBlank()) {
            throw new RuntimeException("Clé API OpenRouteService non configurée");
        }

        try {
            String url;

            // Si on a des coordonnées
            if (latitude != null && longitude != null) {
                url = "https://api.openrouteservice.org/geocode/reverse"
                        + "?api_key=" + openrouteApiKey
                        + "&point.lat=" + latitude
                        + "&point.lon=" + longitude;
            }
            // Sinon, on utilise le nom de la ville
            else if (city != null && !city.trim().isEmpty()) {
                url = "https://api.openrouteservice.org/geocode/search"
                        + "?api_key=" + openrouteApiKey
                        + "&text=" + city.replace(" ", "%20");
            } else {
                throw new RuntimeException("Il faut fournir soit un nom de ville, soit des coordonnées (latitude/longitude)");
            }

            var response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("Erreur de réponse OpenRouteService: " + response.getStatusCode());
            }

            var root = objectMapper.readTree(response.getBody());
            var features = root.path("features");
            if (!features.isArray() || features.isEmpty()) {
                throw new RuntimeException("Aucune localisation trouvée");
            }

            var firstFeature = features.get(0);
            var geometry = firstFeature.path("geometry");
            var coords = geometry.path("coordinates");
            var properties = firstFeature.path("properties");

            double lon = coords.get(0).asDouble();
            double lat = coords.get(1).asDouble();

            // Extraction du pays depuis les propriétés
            String country = properties.path("country").asText("");
            if (country.isEmpty()) {
                // Parfois le pays est dans country_code ou dans les layers
                country = properties.path("country_code").asText("");
            }

            // Extraction de la ville
            String cityName = properties.path("locality").asText("");
            if (cityName.isEmpty()) {
                cityName = properties.path("name").asText("");
            }
            if (cityName.isEmpty() && city != null) {
                cityName = city;
            }

            return new GeoLocation(lat, lon, country, cityName);
        } catch (org.springframework.web.client.ResourceAccessException e) {
            throw new RuntimeException("Impossible de se connecter à l'API OpenRouteService. Vérifiez votre connexion internet et la configuration de la clé API.", e);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la récupération des informations de localisation : " + e.getMessage(), e);
        }
    }

    /// **Permet d'avoir la ville et le pays depuis un point via Operoute**
    public GeoLocation getLocationFromCoordinates(double latitude, double longitude) {
        if (openrouteApiKey == null || openrouteApiKey.isBlank()) {
            throw new RuntimeException("Clé API OpenRouteService non configurée");
        }

        try {
            String url = String.format(
                    "https://api.openrouteservice.org/geocode/reverse?api_key=%s&point.lat=%f&point.lon=%f",
                    openrouteApiKey, latitude, longitude
            );

            var response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("Erreur de réponse OpenRouteService: " + response.getStatusCode());
            }

            var root = objectMapper.readTree(response.getBody());
            var features = root.path("features");
            if (!features.isArray() || features.isEmpty()) {
                throw new RuntimeException("Aucune localisation trouvée");
            }

            var firstFeature = features.get(0);
            var properties = firstFeature.path("properties");

            String country = properties.path("country").asText("");
            String cityName = properties.path("locality").asText("");
            if (cityName.isEmpty()) {
                cityName = properties.path("name").asText("");
            }

            return new GeoLocation(latitude, longitude, country, cityName);
        } catch (org.springframework.web.client.ResourceAccessException e) {
            throw new RuntimeException("Impossible de se connecter à l'API OpenRouteService.", e);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la récupération des informations de localisation : " + e.getMessage(), e);
        }
    }


}

