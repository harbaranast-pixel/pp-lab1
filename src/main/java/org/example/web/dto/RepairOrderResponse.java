package org.example.web.dto;
import org.example.domain.StatusOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RepairOrderResponse(
        String id,
        String carVin,
        Long clientId,
        Long mechanicId,
        StatusOrder status,
        BigDecimal baseCost,
        BigDecimal commercialPrice,
        LocalDateTime completedAt,
        List<TaskResponse> tasks
) {

}
