package org.example.web.dto;


import java.math.BigDecimal;

public record TaskResponse(
        Long id,
        String description,
        BigDecimal detailPrice,
        BigDecimal workPrice,
        BigDecimal totalCost,
        int time,
        boolean completed
) {
}
