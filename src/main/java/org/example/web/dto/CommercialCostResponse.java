package org.example.web.dto;

import java.math.BigDecimal;

public record CommercialCostResponse(String orderId, BigDecimal commercialCost) {
}
