package com.sanam.roombookingsystem.dto.room;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomFilterRequest {

    private String search; // universal search
    private String province;
    private String district;
    private String city;
    private String tole;
    private String location;

    private Integer guests;
    private String roomType;

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    private List<String> amenities;

    private BigDecimal latitude;
    private BigDecimal longitude;
    private Double radiusKm;

    private Integer page = 0;
    private Integer size = 12;
    private String sort = "newest"; // newest, price_asc, price_desc, nearest
}