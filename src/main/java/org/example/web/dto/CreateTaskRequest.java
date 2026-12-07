package org.example.web.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateTaskRequest(
        @NotBlank(message = "Description cannot be blank.")
        @Size(max = 255, message = "Description is too long.") String description,

        @NotNull(message = "Detail price is required.")
        @PositiveOrZero(message = "Detail price cannot be negative.")
        @Digits(integer = 8, fraction = 2, message = "Detail price format is invalid.") BigDecimal detailPrice,

        @NotNull(message = "Work price is required.")
        @PositiveOrZero(message = "Work price cannot be negative.")
        @Digits(integer = 8, fraction = 2, message = "Work price format is invalid.") BigDecimal workPrice,

        @NotNull(message = "Time is required.")
        @PositiveOrZero(message = "Time cannot be negative.") Integer time
) {
}