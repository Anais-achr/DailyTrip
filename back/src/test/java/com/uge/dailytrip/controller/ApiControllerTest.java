package com.uge.dailytrip.controller;

import com.uge.dailytrip.dto.DtoRestaurant;
import com.uge.dailytrip.dto.SearchRestaurant;
import com.uge.dailytrip.dto.TravelTimeResponse;
import com.uge.dailytrip.service.AiService;
import com.uge.dailytrip.service.ApiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiControllerTest {

    private ApiService apiService;
    private AiService aiService;
    private ApiController controller;

    @BeforeEach
    void setUp() {
        apiService = Mockito.mock(ApiService.class);
        aiService = Mockito.mock(AiService.class);
        controller = new ApiController();
        ReflectionTestUtils.setField(controller, "apiService", apiService);
        ReflectionTestUtils.setField(controller, "aiService", aiService);
    }

    @Test
    void searchRestaurantsBuildsSearchObject() {
        Mockito.when(apiService.searchRestaurants(Mockito.any())).thenReturn(List.of());
        controller.searchRestaurants(5, 48.85, 2.35, 3.0, "French", 1, true, false, false, 4.0, List.of(9));

        ArgumentCaptor<SearchRestaurant> captor = ArgumentCaptor.forClass(SearchRestaurant.class);
        Mockito.verify(apiService).searchRestaurants(captor.capture());
        assertEquals(5, captor.getValue().limit());
    }

    @Test
    void searchAnyDelegatesToService() {
        Mockito.when(apiService.searchAny(Mockito.any(), Mockito.eq(4))).thenReturn(List.of());
        ResponseEntity<List<DtoRestaurant>> response = controller.searchAny(4, 48.0, 2.0, 10.0);
        assertEquals(200, response.getStatusCode().value());
    }

    @Test
    void travelTimeReturnsResponse() {
        Mockito.when(apiService.calculateTravelTime(Mockito.any())).thenReturn(new TravelTimeResponse(5.0, "haversine"));
        ResponseEntity<?> response = controller.calculateTravelTime(1, 2, 3, 4);
        assertNotNull(response.getBody());
        assertEquals("haversine", ((TravelTimeResponse) response.getBody()).source());
    }

    @Test
    void locationInfoReturnsErrorWhenServiceThrows() {
        Mockito.when(apiService.getLocationInfo(Mockito.any(), Mockito.isNull(), Mockito.isNull()))
                .thenThrow(new RuntimeException("boom"));
        ResponseEntity<?> response = controller.getLocationInfo("Paris", null, null);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals(500, response.getStatusCode().value());
        assertNotNull(body);
        assertEquals("Erreur lors de la récupération des informations de localisation", body.get("error"));
    }

    @Test
    void generateActivityRejectsInvalidQuantity() {
        ResponseEntity<String> response = controller.generateActivity(0, "City", "Country");
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void generateActivityDelegatesToAi() {
        Mockito.when(aiService.generateResponse(Mockito.anyString())).thenReturn("[{\"name\":\"Tour\"}]");
        ResponseEntity<String> response = controller.generateActivity(2, "Paris", "France");
        assertEquals(200, response.getStatusCode().value());
        assertEquals("[{\"name\":\"Tour\"}]", response.getBody());
    }

    @Test
    void completeActivityValidatesInput() {
        ResponseEntity<String> response = controller.completeActivity("", "FR", "[]");
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void completeRestaurantCallsBothServices() {
        Mockito.when(apiService.searchRestaurants(Mockito.any())).thenReturn(List.of(
                new DtoRestaurant(1, "Bistrot", 0, 0, null, null, null, false, false, false, 4.0, 1, List.of())
        ));
        Mockito.when(aiService.generateResponse(Mockito.anyString())).thenReturn("{\"id\":1}");

        ResponseEntity<String> response = controller.completeRestaurant(48.85, 2.35, 5.0, "[]");
        assertEquals(200, response.getStatusCode().value());
        Mockito.verify(apiService).searchRestaurants(Mockito.any());
    }

    @Test
    void getCoordinatesValidatesParameters() {
        ResponseEntity<?> response = controller.getCoordinatesByName("", "Paris", "FR");
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void getAnyByIdReturnsNullWhenMissingId() {
        assertNull(controller.getAnyById(" "));
    }
}

