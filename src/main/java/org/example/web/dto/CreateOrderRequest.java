package org.example.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateOrderRequest(
        @NotBlank(message = "Car VIN is required.") String carVin,
        @NotNull(message = "Client ID is required.") Long clientId
) {
}
