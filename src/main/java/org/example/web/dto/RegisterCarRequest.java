package org.example.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.Constants;

public record RegisterCarRequest(
        @NotBlank(message = "VIN code cannot be empty.")
        @Size(max = 50, message = "VIN code is too long.") String vinCode,
        @NotBlank(message = "Brand cannot be blank.")
        @Size(max = 100, message = "Brand is too long.") String brand,
        @NotBlank(message = "Model cannot be blank.")
        @Size(max = 100, message = "Model is too long.") String model,
        @NotNull(message = "Year is required.")
        @Min(value = Constants.MIN_MANUFACTURING_YEAR, message = "Year is invalid.") Integer year,
        @NotNull(message = "Car owner ID is required.") Long ownerId
) {
}
