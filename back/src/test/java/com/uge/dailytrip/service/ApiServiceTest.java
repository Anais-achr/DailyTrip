package com.uge.dailytrip.service;

import com.uge.dailytrip.dto.Area;
import com.uge.dailytrip.dto.DtoRestaurant;
import com.uge.dailytrip.dto.GeoLocation;
import com.uge.dailytrip.dto.SearchRestaurant;
import com.uge.dailytrip.dto.TravelTimeRequest;
import com.uge.dailytrip.dto.TravelTimeResponse;
import com.uge.dailytrip.repository.RestaurantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ApiServiceTest {

    private RestaurantRepository repository;
    private ApiService apiService;
    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(RestaurantRepository.class);
        apiService = new ApiService(repository);
        restTemplate = (RestTemplate) ReflectionTestUtils.getField(apiService, "restTemplate");
    }

    @Test
    void searchRestaurantsDelegatesToRepository() {
        SearchRestaurant request = new SearchRestaurant(new Area(2.0, 1.0, 5.0), 1, null, null, null, null, null, null, null);
        Mockito.when(repository.searchRestaurants(request)).thenReturn(List.of(new DtoRestaurant(1, "Name", 0, 0, null, null, null, false, false, false, null, null, List.of())));

        List<DtoRestaurant> result = apiService.searchRestaurants(request);

        assertEquals(1, result.size());
        Mockito.verify(repository).searchRestaurants(request);
    }

    @Test
    void searchAnyBuildsSearchRestaurant() {
        Mockito.when(repository.searchRestaurants(Mockito.any())).thenReturn(List.of());
        apiService.searchAny(new Area(1, 2, 3), 5);
        Mockito.verify(repository).searchRestaurants(Mockito.argThat(req ->
                req.limit() == 5 && req.area().radius() == 3));
    }

    @Test
    void anyByIdReturnsNullWhenRepositoryReturnsNull() {
        Mockito.when(repository.restaurantById("1")).thenReturn(null);
        assertNull(apiService.anyById("1"));
    }

    @Test
    void calculateTravelTimeFallsBackToHaversineWhenNoApiKey() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "");
        TravelTimeRequest request = new TravelTimeRequest(new GeoLocation(48.8566, 2.3522, null, null), new GeoLocation(48.8666, 2.3622, null, null));
        TravelTimeResponse response = apiService.calculateTravelTime(request);
        assertEquals("haversine", response.source());
        assertTrue(response.time() > 0);
    }

    @Test
    void calculateTravelTimeUsesOpenRouteWhenAvailable() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "key");
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        server.expect(once(), requestTo(org.hamcrest.Matchers.containsString("directions/foot-walking")))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andRespond(withSuccess("""
                        { "features": [ { "properties": { "summary": { "duration": 300 } } } ] }
                        """, MediaType.APPLICATION_JSON));

        TravelTimeRequest request = new TravelTimeRequest(new GeoLocation(48.8566, 2.3522, null, null), new GeoLocation(48.8666, 2.3622, null, null));
        TravelTimeResponse response = apiService.calculateTravelTime(request);

        assertEquals("openroute", response.source());
        assertEquals(5.0, response.time(), 0.01);
        server.verify();
    }

    @Test
    void getCoordinateByNameReturnsLatLon() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "key");
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        server.expect(once(), requestTo(org.hamcrest.Matchers.containsString("pelias/v1/search")))
                .andRespond(withSuccess("""
                        { "features": [ { "geometry": { "coordinates": [2.35, 48.85] } } ] }
                        """, MediaType.APPLICATION_JSON));

        double[] coords = apiService.getCoordinateByName("Louvre", "Paris", "France");
        assertArrayEquals(new double[]{48.85, 2.35}, coords, 0.0001);
        server.verify();
    }

    @Test
    void getCoordinateByNameComplainsWhenKeyMissing() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "");
        assertThrows(RuntimeException.class, () -> apiService.getCoordinateByName("A", "B", "C"));
    }

    @Test
    void getLocationInfoFromCity() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "key");
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        server.expect(once(), requestTo(org.hamcrest.Matchers.containsString("pelias/v1/search")))
                .andRespond(withSuccess("""
                        { "features": [ { "geometry": { "coordinates": [2.35, 48.85] },
                                          "properties": { "country": "France", "locality": "Paris" } } ] }
                        """, MediaType.APPLICATION_JSON));
        GeoLocation location = apiService.getLocationInfo("Paris", null, null);
        assertEquals("France", location.country());
        assertEquals("Paris", location.city());
        server.verify();
    }

    @Test
    void getLocationInfoFromCoordinates() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "key");
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        server.expect(once(), requestTo(org.hamcrest.Matchers.containsString("pelias/v1/reverse")))
                .andRespond(withSuccess("""
                        { "features": [ { "geometry": { "coordinates": [2.35, 48.85] },
                                          "properties": { "country": "France", "locality": "Paris" } } ] }
                        """, MediaType.APPLICATION_JSON));
        GeoLocation location = apiService.getLocationInfo(null, 48.85, 2.35);
        assertEquals(48.85, location.latitude());
        assertEquals(2.35, location.longitude());
        server.verify();
    }

    @Test
    void getLocationFromCoordinatesReturnsCity() {
        ReflectionTestUtils.setField(apiService, "openrouteApiKey", "key");
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        server.expect(once(), requestTo(org.hamcrest.Matchers.containsString("pelias/v1/reverse")))
                .andRespond(withSuccess("""
                        { "features": [ { "properties": { "country": "France", "locality": "Paris" } } ] }
                        """, MediaType.APPLICATION_JSON));
        GeoLocation location = apiService.getLocationFromCoordinates(48.85, 2.35);
        assertEquals("Paris", location.city());
        server.verify();
    }
}

