package org.example.e2e;

import org.example.web.dto.MechanicResponse;
import org.example.web.dto.RepairOrderResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MechanicAvailabilityE2ETest extends AbstractE2ETest {
    @Test
    void assigningBusyMechanic_shouldReturn409AndKeepBothOrders() {
        MechanicResponse mechanic = api.registerMechanic();

        RepairOrderResponse first = approvedOrderWithMechanic(mechanic);
        RepairOrderResponse firstStarted = api.post(
                "/api/orders/" + first.id() + "/start", Map.of(), RepairOrderResponse.class);

        var client = api.registerClient();
        var car = api.registerCar(client, "VIN-BUSY");
        RepairOrderResponse second = api.createOrder(client, car);
        second = api.post("/api/orders/" + second.id() + "/tasks/batch",
                Map.of("tasks", java.util.List.of(Map.of(
                        "description", "Task",
                        "detailPrice", new BigDecimal("100.00"),
                        "workPrice", new BigDecimal("100.00"),
                        "time", 30))),
                RepairOrderResponse.class);
        api.post("/api/orders/" + second.id() + "/diagnose", Map.of(), RepairOrderResponse.class);
        api.post("/api/orders/" + second.id() + "/approve", Map.of(), RepairOrderResponse.class);

        var response = api.exchangePost("/api/orders/" + second.id() + "/mechanic",
                Map.of("mechanicId", mechanic.id()));
        api.assertProblemDetail(response, HttpStatus.CONFLICT);

        RepairOrderResponse unchangedFirst = api.get("/api/orders/" + first.id(), RepairOrderResponse.class);
        RepairOrderResponse unchangedSecond = api.get("/api/orders/" + second.id(), RepairOrderResponse.class);
        assertEquals("IN_PROGRESS", unchangedFirst.status().name());
        assertEquals("APPROVED", unchangedSecond.status().name());
    }

    @Test
    void startingOrderAfterMechanicBecameBusy_shouldReturn409AndKeepApproved() {
        MechanicResponse mechanic = api.registerMechanic();
        RepairOrderResponse first = approvedOrderWithMechanic(mechanic);
        RepairOrderResponse second = approvedOrderWithMechanic(mechanic);

        api.post("/api/orders/" + first.id() + "/start", Map.of(), RepairOrderResponse.class);
        var response = api.exchangePost("/api/orders/" + second.id() + "/start", Map.of());

        api.assertProblemDetail(response, HttpStatus.CONFLICT);
        assertEquals("APPROVED",
                api.get("/api/orders/" + second.id(), RepairOrderResponse.class).status().name());
    }

    private RepairOrderResponse approvedOrderWithMechanic(MechanicResponse mechanic) {
        RepairOrderResponse order = api.approvedOrder();
        api.post("/api/orders/" + order.id() + "/mechanic",
                Map.of("mechanicId", mechanic.id()), RepairOrderResponse.class);
        return api.get("/api/orders/" + order.id(), RepairOrderResponse.class);
    }
}
