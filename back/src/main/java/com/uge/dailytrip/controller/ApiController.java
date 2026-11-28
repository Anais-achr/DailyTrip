package com.uge.dailytrip.controller;

import com.uge.dailytrip.dto.*;
import com.uge.dailytrip.service.AiService;
import com.uge.dailytrip.service.ApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/// ========== ========== ========== ========== ========== ========== ///
/// Controller de l'API
/// ========== ========== ========== ========== ========== ========== ///

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ApiController {

    @Autowired
    private ApiService apiService;

    @Autowired
    private AiService aiService;

    /// Permet de faire une requête à la BD pour rechercher des restaurants
    @GetMapping("/search/restaurant")
    public ResponseEntity<List<DtoRestaurant>> searchRestaurants(
            @RequestParam int limit, @RequestParam double latitude, @RequestParam double longitude, @RequestParam double rayon,
            @RequestParam(required = false) String cuisine, @RequestParam(required = false) Integer price, @RequestParam(required = false) Boolean vegan,
            @RequestParam(required = false) Boolean gluten, @RequestParam(required = false) Boolean vegetarian, @RequestParam(required = false) Double rating,
            @RequestParam(required = false) List<Integer> exclude) {

        var area = new Area(longitude, latitude, rayon);
        var searchRestaurant = new SearchRestaurant(area, limit, cuisine, price, vegan, gluten, vegetarian, rating, exclude);

        List<DtoRestaurant> restaurants = apiService.searchRestaurants(searchRestaurant);
        return ResponseEntity.ok(restaurants);
    }

    /// Affichage d'une liste aléatoire de resto et activité depuis une zone de recher
    /// Objectif : pour avoir dès le début des propositions quand l'utilisateur arrive dans la page de configuration
    @GetMapping("/search/any")
    public ResponseEntity<List<DtoRestaurant>> searchAny(@RequestParam int limit, @RequestParam double latitude, @RequestParam double longitude, @RequestParam double rayon) {

        var area = new Area(longitude, latitude, rayon);

        var places = apiService.searchAny(area, 4);
        return ResponseEntity.ok(places);
    }

    /// Calcul tu temps de trajet entre deux points
    /// Info :
    ///     1) le résultat est en minute de marche à pied
    ///     2) si possible utilisation de l'API externe OpenRoute sinon formule de math de Haversine
    @GetMapping("/travel-time")
    public ResponseEntity<TravelTimeResponse> calculateTravelTime(@RequestParam double startLatitude, @RequestParam double startLongitude, @RequestParam double endLatitude, @RequestParam double endLongitude) {

        var request = new TravelTimeRequest(new com.uge.dailytrip.dto.GeoLocation(startLatitude, startLongitude), new com.uge.dailytrip.dto.GeoLocation(endLatitude, endLongitude));

        var response = apiService.calculateTravelTime(request);
        return ResponseEntity.ok(response);
    }

    /// Fonction unifiée pour récupérer les coordonnées et le pays
    @GetMapping("/location-info")
    public ResponseEntity<?> getLocationInfo(@RequestParam(required = false) String city, @RequestParam(required = false) Double latitude, @RequestParam(required = false) Double longitude) {
        try {
            var geoLocation = apiService.getLocationInfo(city, latitude, longitude);
            return ResponseEntity.ok(Map.of("latitude", geoLocation.latitude(), "longitude", geoLocation.longitude(), "country", geoLocation.country() != null ? geoLocation.country() : "", "city", geoLocation.city() != null ? geoLocation.city() : ""));
        } catch (RuntimeException e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur lors de la récupération des informations de localisation", "message", e.getMessage()));
        }
    }

    /// Pour tester l'IA avec un simple string
    @PostMapping("/ai/chat")
    public ResponseEntity<String> generateResponsePrompt(@RequestBody String prompt) {
        try {
            if (prompt == null || prompt.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("erreur : Le prompt ne peut pas être vide");
            }
            var response = aiService.generateResponse(prompt);
            if (response.isEmpty()) {
                return ResponseEntity.badRequest().body("erreur : Le résultat est vide");
            }
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /// Permet de directement générer des activités touristiques
    @GetMapping("/ai/activity")
    public ResponseEntity<String> generateActivity(@RequestParam int quantity, @RequestParam String city, @RequestParam String country) {
        if (quantity < 0 || quantity > 11) {
            return ResponseEntity.badRequest().body("erreur : la quantité demandé doit être entre 1 et 10");
        }
        if (city == null || city.trim().isEmpty() || country == null || country.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("erreur : la ville et le pays doit être renseigné");
        }
        try {
            var response = aiService.generateResponse("Give me a JSON(name(official), type, duration(in hour)) of " + quantity + " touristic activity to do in the city of " + city + " in " + country + ", give me only the JSON no more information or comments");
            if (response.isEmpty()) {
                return ResponseEntity.badRequest().body("erreur : le résultat est vide");
            }
            var json = AiService.cleanJsonList(response);
            return ResponseEntity.ok(json);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /// Génère une activity compatible avec un programme
    @GetMapping("/ai/complet/activity")
    public ResponseEntity<String> completeActivity(@RequestParam String city, @RequestParam String country, @RequestParam String json) {

        if (city == null || city.trim().isEmpty() || country == null || country.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("erreur : la ville et le pays doit être renseigné");
        }
        if (json == null || json.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("erreur : je json du programme ne doit pas être vide ou null");
        }
        try {
            var response = aiService.generateResponse("Complete the missing activity in this day program for " + city + ", " + country + ": " + json + "; return ONLY one JSON object {\"name\":\"<short_place_name (without visit or other action and different from all in the program and not a restaurant)>\",\"type\":\"touristic\",\"duration\":<number>} with no text or comments.");
            if (response.isEmpty()) {
                return ResponseEntity.badRequest().body("erreur : le résultat est vide");
            }
            var cleanJson = AiService.cleanJsonClassic(response);
            return ResponseEntity.ok(cleanJson);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /// Permet de trouver un restaurant compatible avec un programme
    @GetMapping("ai/complet/restaurant")
    public ResponseEntity<String> completeRestaurant(@RequestParam double latitude, @RequestParam double longitude, @RequestParam double rayon, @RequestParam String program) {
        if (program == null || program.isEmpty()) {
            return ResponseEntity.badRequest().body("erreur : le programme est vide");
        }
        if (rayon < 0.0) {
            return ResponseEntity.badRequest().body("erreur : le rayon de recherche doit être positif");
        }
        try {
            var searchRestaurant = new SearchRestaurant(new Area(longitude, latitude, rayon), 20, null, null, false, false, false, null, null);
            var restaurants = apiService.searchRestaurants(searchRestaurant);
            var response = aiService.generateResponse("Given this day program: " + program + " and this list of restaurants: " + restaurants.toString() + ", pick the single best different restaurant for this program and return ONLY one JSON object {\"id\":<id>,\"name\":\"<official name>\",\"type\":\"restaurant\",\"duration\":<number>} with no text or comments.");
            return ResponseEntity.ok(AiService.cleanJsonClassic(response));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /// Permet d'obtenir la position d'une activité générée par l'IA
    @GetMapping("/coordinates/activity")
    public ResponseEntity<?> getCoordinatesByName(@RequestParam String name, @RequestParam String city, @RequestParam String country) {
        if (country == null || country.trim().isEmpty() || city == null || city.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Erreur : un des paramètre est null ou vide");
        }
        try {
            var coords = apiService.getCoordinateByName(name, city, country);
            return ResponseEntity.ok(Map.of("latitude", coords[0], "longitude", coords[1]));
        } catch (RuntimeException e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur lors de la récupération des coordonnées", "message", e.getMessage(), "name", name, "city", city, "country", country));
        }
    }

    /// Permet d'avoir une place depuis un ID
    @GetMapping("/search/anyById")
    public DtoRestaurant getAnyById(@RequestParam String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        return apiService.anyById(id);
    }
}

