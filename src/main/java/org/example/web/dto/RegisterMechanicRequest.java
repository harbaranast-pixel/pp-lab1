package org.example.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterMechanicRequest(
        @NotBlank(message = "Mechanic's name cannot be blank.")
        @Size(max = 150, message = "Mechanic's name is too long.") String name,
        @NotBlank(message = "Mechanic's specialization cannot be blank.")
        @Size(max = 100, message = "Mechanic's specialization is too long.") String specialization
) {
}
