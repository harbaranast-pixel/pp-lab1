package org.example.web.dto;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.testutil.EntityTestUtils;
import org.example.web.mapper.ApiMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class WebResponseMappingTest {
    private final ApiMapper mapper = new ApiMapper();

    @Test
    void carResponse_mapsCarAndOwner() {
        Client owner = client(3L);
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, owner);

        assertEquals(new CarResponse("VIN123", "Toyota", "Camry", 2020, 3L), mapper.toResponse(car));
    }

    @Test
    void clientResponse_mapsClientFields() {
        Client client = client(3L);

        assertEquals(new ClientResponse(3L, "Alex Morgan", "555-0100"), mapper.toResponse(client));
    }

    @Test
    void mechanicResponse_mapsMechanicFields() {
        Mechanic mechanic = mechanic(8L);

        assertEquals(new MechanicResponse(8L, "Taylor Smith", "Engine"), mapper.toResponse(mechanic));
    }

    @Test
    void taskResponse_mapsCostTimeAndCompletionState() {
        Task task = new Task("Oil change", new BigDecimal("12.50"), new BigDecimal("7.50"), 30);
        EntityTestUtils.setField(task, "id", 11L);

        assertEquals(new TaskResponse(
                11L,
                "Oil change",
                new BigDecimal("12.50"),
                new BigDecimal("7.50"),
                new BigDecimal("20.00"),
                30,
                false
        ), mapper.toResponse(task));
    }

    @Test
    void repairOrderResponse_mapsRelationsAndTasksWithoutMechanic() {
        Client client = client(3L);
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, client);
        RepairOrder order = new RepairOrder(car, client);
        EntityTestUtils.setField(order, "id", "order-1");
        Task task = new Task("Oil change", new BigDecimal("12.50"), new BigDecimal("7.50"), 30);
        order.addTasks(List.of(task));
        EntityTestUtils.setField(task, "id", 11L);

        RepairOrderResponse response = mapper.toResponse(order);

        assertEquals("order-1", response.id());
        assertEquals("VIN123", response.carVin());
        assertEquals(3L, response.clientId());
        assertNull(response.mechanicId());
        assertEquals(StatusOrder.CREATED, response.status());
        assertEquals(new BigDecimal("20.00"), response.baseCost());
        assertEquals(List.of(mapper.toResponse(task)), response.tasks());
        assertFalse(response.tasks().get(0).completed());
    }

    @Test
    void repairOrderResponse_mapsAssignedMechanic() {
        Client client = client(3L);
        RepairOrder order = new RepairOrder(new Car("VIN123", "Toyota", "Camry", 2020, client), client);
        Mechanic mechanic = mechanic(8L);
        order.assignMechanic(mechanic);

        assertEquals(8L, mapper.toResponse(order).mechanicId());
    }

    private static Client client(long id) {
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", id);
        return client;
    }

    private static Mechanic mechanic(long id) {
        Mechanic mechanic = new Mechanic("Taylor Smith", "Engine");
        EntityTestUtils.setField(mechanic, "id", id);
        return mechanic;
    }
}
