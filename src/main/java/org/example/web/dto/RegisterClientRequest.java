package org.example.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterClientRequest(
        @NotBlank(message = "Client name cannot be blank.")
        @Size(max = 150, message = "Client name is too long.") String name,
        @NotBlank(message = "Client phone cannot be blank.")
        @Size(max = 50, message = "Client phone is too long.") String phone)
{
}
