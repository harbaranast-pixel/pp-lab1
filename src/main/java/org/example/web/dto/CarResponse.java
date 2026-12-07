package org.example.web.dto;


public record CarResponse(String vinCode, String brand, String model, int year, Long ownerId) {
}
