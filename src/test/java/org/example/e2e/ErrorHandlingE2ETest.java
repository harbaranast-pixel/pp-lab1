package org.example.e2e;

import org.example.web.dto.ClientResponse;
import org.example.web.dto.RepairOrderResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorHandlingE2ETest extends AbstractE2ETest {
    @ParameterizedTest
    @ValueSource(strings = {"blank", "long"})
    void validationErrors_shouldReturn400WithErrorsList(String scenario) {
        Object body = scenario.equals("blank")
                ? Map.of("name", " ", "phone", "")
                : Map.of("name", "x".repeat(151), "phone", "123");
        var response = api.exchangePost("/api/clients", body);
        api.assertProblemDetail(response, HttpStatus.BAD_REQUEST);
        response.expectBody().jsonPath("$.errors").isArray();
    }

    @Test
    void missingResources_shouldReturn404() {
        api.assertProblemDetail(api.exchangeGet("/api/clients/999999"), HttpStatus.NOT_FOUND);
        api.assertProblemDetail(api.exchangeGet("/api/orders/" + UUID.randomUUID()), HttpStatus.NOT_FOUND);
    }

    @Test
    void duplicateVinAndPhone_shouldReturn409() {
        ClientResponse client = api.registerClient();
        var car = api.registerCar(client, "VIN-DUPLICATE");
        var duplicateVin = api.exchangePost("/api/cars", Map.of(
                "vinCode", car.vinCode(),
                "brand", "Brand",
                "model", "Model",
                "year", 2020,
                "ownerId", client.id()));

        api.assertProblemDetail(duplicateVin, HttpStatus.CONFLICT);
        var duplicatePhone = api.exchangePost("/api/clients",
                Map.of("name", "Duplicate", "phone", client.phone()));
        api.assertProblemDetail(duplicatePhone, HttpStatus.CONFLICT);
    }

    @Test
    void invalidStatusFilter_shouldReturn400() {
        api.assertProblemDetail(api.exchangeGet("/api/orders?status=completed"), HttpStatus.BAD_REQUEST);
    }

    @Test
    void statusFilter_shouldReturn200() {
        api.approvedOrder();
        api.exchangeGet("/api/orders?status=APPROVED")
                .expectStatus().isOk()
                .expectBody(List.class);
    }

    @Test
    void approvingEmptyOrder_shouldReturn409() {
        ClientResponse client = api.registerClient();
        var car = api.registerCar(client, "VIN-EMPTY");
        RepairOrderResponse order = api.createOrder(client, car);

        api.post("/api/orders/" + order.id() + "/diagnose", Map.of(), RepairOrderResponse.class);
        api.assertProblemDetail(api.exchangePost(
                "/api/orders/" + order.id() + "/approve", Map.of()), HttpStatus.CONFLICT);
    }

    @Test
    void startingWithoutMechanic_shouldReturn409() {
        RepairOrderResponse order = api.approvedOrder();
        api.post("/api/orders/" + order.id() + "/mechanic",
                Map.of("mechanicId", null), RepairOrderResponse.class);
        api.assertProblemDetail(api.exchangePost(
                "/api/orders/" + order.id() + "/start", Map.of()), HttpStatus.CONFLICT);
    }

    @Test
    void forbiddenTransitionFromCreated_shouldReturn409() {
        ClientResponse client = api.registerClient();
        var car = api.registerCar(client, "VIN-CREATED");
        RepairOrderResponse order = api.createOrder(client, car);

        api.assertProblemDetail(api.exchangePost(
                "/api/orders/" + order.id() + "/approve", Map.of()), HttpStatus.CONFLICT);
    }

    @Test
    void modifyingOrCancellingCompletedOrder_shouldReturn409() {
        RepairOrderResponse completed = api.completedOrder(
                new BigDecimal("45.50"), BigDecimal.ZERO, 30);

        api.assertProblemDetail(api.exchangePost(
                "/api/orders/" + completed.id() + "/tasks",
                Map.of("description", "Late", "detailPrice", 1, "workPrice", 1, "time", 1)),
                HttpStatus.CONFLICT);
        api.assertProblemDetail(api.exchangePost(
                "/api/orders/" + completed.id() + "/cancel", Map.of()), HttpStatus.CONFLICT);
    }

    @Test
    void genericPutStatus_shouldBe4xx() {
        ClientResponse client = api.registerClient();
        var car = api.registerCar(client, "VIN-PUT");
        RepairOrderResponse order = api.createOrder(client, car);

        api.exchangePut("/api/orders/" + order.id() + "/status",
                Map.of("status", "COMPLETED"))
                .expectStatus().is4xxClientError();
    }
}
