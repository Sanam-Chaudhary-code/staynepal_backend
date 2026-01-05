package com.sanam.roombookingsystem.specification;

import com.sanam.roombookingsystem.dto.room.RoomFilterRequest;
import com.sanam.roombookingsystem.entity.Room;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class RoomSpecification {

    public static Specification<Room> publicFilter(RoomFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Only approved + available rooms
            predicates.add(cb.equal(root.get("listingStatus"), Room.ListingStatus.APPROVED));
            predicates.add(cb.isTrue(root.get("isAvailable")));

            // 2. Universal search
            if (isNotBlank(filter.getSearch())) {
                String pattern = "%" + filter.getSearch().toLowerCase().trim() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("city")), pattern),
                        cb.like(cb.lower(root.get("district")), pattern),
                        cb.like(cb.lower(root.get("tole")), pattern)
                ));
            } else {
                if (isNotBlank(filter.getCity())) {
                    predicates.add(cb.like(cb.lower(root.get("city")), filter.getCity().toLowerCase() + "%"));
                }
                if (isNotBlank(filter.getDistrict())) {
                    predicates.add(cb.like(cb.lower(root.get("district")), filter.getDistrict().toLowerCase() + "%"));
                }
                if (isNotBlank(filter.getLocation())) {
                    predicates.add(cb.like(cb.lower(root.get("tole")), "%" + filter.getLocation().toLowerCase() + "%"));
                }
            }

            // 3. Price range - FIXED: Use pricePerMonth for sorting
            if (filter.getMinPrice() != null && filter.getMinPrice().compareTo(BigDecimal.ZERO) > 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("pricePerMonth"), filter.getMinPrice()));
            }
            if (filter.getMaxPrice() != null && filter.getMaxPrice().compareTo(BigDecimal.ZERO) > 0) {
                predicates.add(cb.lessThanOrEqualTo(root.get("pricePerMonth"), filter.getMaxPrice()));
            }

            // 4. Room type
            if (isNotBlank(filter.getRoomType())) {
                try {
                    predicates.add(cb.equal(root.get("roomType"), Room.RoomType.valueOf(filter.getRoomType().toUpperCase())));
                } catch (IllegalArgumentException ignored) {
                }
            }

            // 5. Guests
            if (filter.getGuests() != null && filter.getGuests() > 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("maxGuests"), filter.getGuests()));
            }

            // 6. Amenities
            if (filter.getAmenities() != null && !filter.getAmenities().isEmpty()) {
                for (String amenity : filter.getAmenities()) {
                    if (isNotBlank(amenity)) {
                        predicates.add(cb.isMember(amenity.toLowerCase().trim(), root.get("amenities")));
                    }
                }
            }

            // 7. GEO-LOCATION SEARCH
            if (filter.getLatitude() != null && filter.getLongitude() != null && filter.getRadiusKm() != null) {
                double lat = filter.getLatitude().doubleValue();
                double lon = filter.getLongitude().doubleValue();
                double radiusKm = filter.getRadiusKm();

                // Bounding box (fast pre-filter)
                double latDelta = radiusKm / 111.0;
                double lonDelta = radiusKm / (111.0 * Math.cos(Math.toRadians(lat)));

                Predicate latRange = cb.between(root.get("latitude"), lat - latDelta, lat + latDelta);
                Predicate lonRange = cb.between(root.get("longitude"), lon - lonDelta, lon + lonDelta);

                predicates.add(cb.and(latRange, lonRange));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // Admin filter - FIXED: Use listingStatus
    public static Specification<Room> adminFilter(String status, String ownerEmail) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (isNotBlank(status)) {
                try {
                    p.add(cb.equal(root.get("listingStatus"), Room.ListingStatus.valueOf(status.toUpperCase())));
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (isNotBlank(ownerEmail)) {
                p.add(cb.equal(root.get("owner").get("email"), ownerEmail));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean isNotBlank(String str) {
        return str != null && !str.trim().isEmpty();
    }
}