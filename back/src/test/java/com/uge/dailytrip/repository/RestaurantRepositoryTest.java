package com.uge.dailytrip.repository;

import com.uge.dailytrip.dto.Area;
import com.uge.dailytrip.dto.DtoRestaurant;
import com.uge.dailytrip.dto.SearchRestaurant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RestaurantRepositoryTest extends AbstractRepositoryTest {

    @Test
    void searchRestaurantsWithinRadius() {
        RestaurantRepository repository = new RestaurantRepository(dsl);
        var request = new SearchRestaurant(new Area(2.3522, 48.8566, 5.0), 5, null, null, null, null, null, null, null);

        var result = repository.searchRestaurants(request);
        assertFalse(result.isEmpty());
        assertEquals(1, result.getFirst().id());
    }

    @Test
    void searchRestaurantsFiltersCuisine() {
        RestaurantRepository repository = new RestaurantRepository(dsl);
        var request = new SearchRestaurant(new Area(2.3522, 48.8566, 1000.0), 5, "Italian", null, null, null, null, null, null);

        var result = repository.searchRestaurants(request);
        assertEquals(List.of(2), result.stream().map(DtoRestaurant::id).toList());
    }

    @Test
    void anyByIdReturnsRestaurant() {
        RestaurantRepository repository = new RestaurantRepository(dsl);
        assertNotNull(repository.restaurantById("1"));
        assertNull(repository.restaurantById("99"));
    }
}


