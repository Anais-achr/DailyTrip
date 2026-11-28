package com.uge.dailytrip.repository;

import com.uge.dailytrip.dto.Area;
import com.uge.dailytrip.dto.DtoRestaurant;
import com.uge.dailytrip.dto.SearchRestaurant;
import org.jooq.DSLContext;
import org.jooq.SelectConditionStep;
import org.jooq.impl.DSL;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.jooq.Field;
import org.jooq.Record;

import static com.uge.dailytrip.jooq.Tables.*;

@Repository
public class RestaurantRepository {
    private final DSLContext dsl;

    @Autowired
    public RestaurantRepository(DSLContext dsl) {
        Objects.requireNonNull(dsl);
        this.dsl = dsl;
    }

    /// **calcul de la distance avec Haversine pour le SQL**
    private Field<Double> distanceField(double lat, double lon) {
        double R = 6371.0;
        return DSL.field("({0} * acos(cos(radians({1})) * cos(radians({2})) * cos(radians({3}) - radians({4})) + sin(radians({1})) * sin(radians({2}))))",
                Double.class,
                DSL.val(R),
                DSL.val(lat),
                PLACE.LATITUDE,
                PLACE.LONGITUDE,
                DSL.val(lon));
    }

    /// **Fait une requête pour chercher des restaurants**
    public List<DtoRestaurant> searchRestaurants(SearchRestaurant req) {
        Objects.requireNonNull(req);
        long start = System.currentTimeMillis();
        SelectConditionStep<? extends Record> baseQuery = buildBaseQuery(req.area());
        SelectConditionStep<? extends Record> filtered = applyFilters(baseQuery, req);

        List<Record> restaurantRecords = new ArrayList<>(filtered
                .limit(req.limit())
                .fetch());

        List<Integer> restaurantIds = restaurantRecords.stream()
                .map(r -> r.get("id", Integer.class))
                .collect(Collectors.toList());

        Map<Integer, List<String>> cuisinesByRestaurant = loadCuisines(restaurantIds);
        var response = restaurantRecords.stream()
                .map(r -> mapRestaurant(r, cuisinesByRestaurant))
                .collect(Collectors.toList());
        System.out.println("Temps écoulé searchRestaurants : " + (System.currentTimeMillis() - start) + " ms");
        return response;
    }

    private SelectConditionStep<? extends Record> buildBaseQuery(Area area) {
        Objects.requireNonNull(area);

        Field<Double> distance = distanceField(area.latitude(), area.longitude());

        return (SelectConditionStep<? extends Record>) dsl.select(
                        PLACE.ID.as("id"),
                        PLACE.NAME,
                        PLACE.LATITUDE,
                        PLACE.LONGITUDE,
                        PLACE.ADDRESS,
                        PLACE.OPEN_HOURS,
                        RESTAURANT.AWARDS,
                        RESTAURANT.VEGAN,
                        RESTAURANT.GLUTEN,
                        RESTAURANT.VEGETARIAN,
                        RESTAURANT.AVG_RATING,
                        RESTAURANT.ID_PRICE_LEVEL.as("priceLevel"),
                        DSL.val("restaurant").as("resultType"),
                        distance.as("distance")
                )
                .from(RESTAURANT)
                .join(PLACE).on(RESTAURANT.ID_PLACE.eq(PLACE.ID))
                .where(distance.le(area.radius()))
                .and(PLACE.LATITUDE.isNotNull())
                .and(PLACE.LONGITUDE.isNotNull())
                .orderBy(distance.asc());
    }

    private SelectConditionStep<? extends Record> applyFilters(SelectConditionStep<? extends Record> query, SearchRestaurant req) {
        Objects.requireNonNull(req);
        Objects.requireNonNull(query);
        if (req.cuisine() != null && !req.cuisine().isEmpty()) {
            query = query.andExists(
                    DSL.selectOne()
                            .from(RESTAURANT_CUISINE)
                            .join(CUISINE).on(RESTAURANT_CUISINE.ID_CUISINE.eq(CUISINE.ID))
                            .where(RESTAURANT_CUISINE.ID_RESTAURANT.eq(RESTAURANT.ID))
                            .and(CUISINE.NAME.eq(req.cuisine()))
            );
        }
        if (req.price() != null) query = query.and(RESTAURANT.ID_PRICE_LEVEL.eq(req.price()));
        if (req.vegan() == Boolean.TRUE) query = query.and(RESTAURANT.VEGAN.isTrue());
        if (req.gluten() == Boolean.TRUE) query = query.and(RESTAURANT.GLUTEN.isTrue());
        if (req.vegetarian() == Boolean.TRUE) query = query.and(RESTAURANT.VEGETARIAN.isTrue());
        if (req.rating() != null) query = query.and(RESTAURANT.AVG_RATING.ge(BigDecimal.valueOf(req.rating())));
        if (req.exclude() != null && !req.exclude().isEmpty()) query = query.and(PLACE.ID.notIn(req.exclude()));
        return query;
    }


    private Map<Integer, List<String>> loadCuisines(List<Integer> restaurantIds) {
        if (restaurantIds.isEmpty()) return Map.of();

        return dsl.select(RESTAURANT_CUISINE.ID_RESTAURANT, CUISINE.NAME)
                .from(RESTAURANT_CUISINE)
                .join(CUISINE).on(RESTAURANT_CUISINE.ID_CUISINE.eq(CUISINE.ID))
                .where(RESTAURANT_CUISINE.ID_RESTAURANT.in(restaurantIds))
                .fetchGroups(RESTAURANT_CUISINE.ID_RESTAURANT, CUISINE.NAME);
    }


    private DtoRestaurant mapRestaurant(Record r, Map<Integer, List<String>> cuisinesByRestaurant) {
        Integer id = r.get("id", Integer.class);
        BigDecimal latBd = r.get(PLACE.LATITUDE, BigDecimal.class);
        BigDecimal lonBd = r.get(PLACE.LONGITUDE, BigDecimal.class);
        BigDecimal avgBd = r.get(RESTAURANT.AVG_RATING, BigDecimal.class);

        double latVal = latBd != null ? latBd.doubleValue() : 0.0;
        double lonVal = lonBd != null ? lonBd.doubleValue() : 0.0;
        Double avgVal = avgBd != null ? avgBd.doubleValue() : null;
        Integer priceLevel = r.get("priceLevel", Integer.class);

        return new DtoRestaurant(
                id,
                r.get(PLACE.NAME, String.class),
                latVal,
                lonVal,
                r.get(PLACE.ADDRESS, String.class),
                r.get(PLACE.OPEN_HOURS, String.class),
                r.get(RESTAURANT.AWARDS, String.class),
                r.get(RESTAURANT.VEGAN, Boolean.class),
                r.get(RESTAURANT.GLUTEN, Boolean.class),
                r.get(RESTAURANT.VEGETARIAN, Boolean.class),
                avgVal,
                priceLevel,
                cuisinesByRestaurant.getOrDefault(id, List.of())
        );
    }


    public DtoRestaurant restaurantById(String id) {
        Objects.requireNonNull(id);
        Integer restaurantId = Integer.valueOf(id);

        long start = System.currentTimeMillis();
        var r = dsl.select(
                        PLACE.ID.as("id"),
                        PLACE.NAME,
                        PLACE.LATITUDE,
                        PLACE.LONGITUDE,
                        PLACE.ADDRESS,
                        PLACE.OPEN_HOURS,
                        RESTAURANT.AWARDS,
                        RESTAURANT.VEGAN,
                        RESTAURANT.GLUTEN,
                        RESTAURANT.VEGETARIAN,
                        RESTAURANT.AVG_RATING,
                        RESTAURANT.ID_PRICE_LEVEL.as("priceLevel"),
                        DSL.val("restaurant").as("resultType")
                )
                .from(RESTAURANT)
                .join(PLACE).on(RESTAURANT.ID_PLACE.eq(PLACE.ID))
                .where(RESTAURANT.ID.eq(restaurantId))
                .fetchOne();

        if (r == null) {
            return null;
        }
        Map<Integer, List<String>> cuisinesByRestaurant = loadCuisines(List.of(restaurantId));
        System.out.println("Temps écoulé restaurantById : " + (System.currentTimeMillis() - start) + " ms");
        return mapRestaurant(r, cuisinesByRestaurant);
    }


}
