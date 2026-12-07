package org.example.integration;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.repository.CarRepository;
import org.example.repository.ClientRepository;
import org.example.repository.RepairOrderRepository;
import org.example.service.AutoRepairService;
import org.example.support.AbstractPostgresTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
class OrderApiIntegrationTest extends AbstractPostgresTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private AutoRepairService service;
    @Autowired private RepairOrderRepository orderRepository;
    @Autowired private ClientRepository clientRepository;
    @Autowired private CarRepository carRepository;

    @BeforeEach
    void cleanDatabase() {
        orderRepository.deleteAll();
        carRepository.deleteAll();
        clientRepository.deleteAll();
    }

    @Test
    void approveEmptyOrder_shouldReturn409AndRemainDiagnosed() throws Exception {
        Fixture fixture = diagnosedFixture(false);

        mockMvc.perform(post("/api/orders/{id}/approve", fixture.order().getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Business Rule Violation"));

        assertEquals(StatusOrder.DIAGNOSED,
                orderRepository.findById(fixture.order().getId()).orElseThrow().getStatus());
    }

    @Test
    void invalidSecondTask_shouldReturn400AndSaveNoTasks() throws Exception {
        Fixture fixture = createdFixture();

        mockMvc.perform(post("/api/orders/{id}/tasks/batch", fixture.order().getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tasks": [
                                    {"description":"Valid","detailPrice":10.00,"workPrice":5.00,"time":20},
                                    {"description":" ","detailPrice":-1,"workPrice":0,"time":-1}
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));

        assertEquals(0, orderRepository.findById(fixture.order().getId()).orElseThrow().getTasks().size());
    }

    @Test
    void unknownOrder_shouldReturn404ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"));
    }

    @Test
    void getOrders_shouldFilterDiagnosedStatus() throws Exception {
        Fixture diagnosed = diagnosedFixture(true);
        Fixture created = createdFixture();

        mockMvc.perform(get("/api/orders").param("status", "DIAGNOSED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '%s')]".formatted(diagnosed.order().getId())).exists())
                .andExpect(jsonPath("$[?(@.id == '%s')]".formatted(created.order().getId())).doesNotExist());
    }

    private Fixture createdFixture() {
        String suffix = UUID.randomUUID().toString();
        Client client = clientRepository.save(new Client("Client " + suffix, "phone-" + suffix));
        Car car = carRepository.save(new Car("VIN-" + suffix, "Brand", "Model", 2020, client));
        RepairOrder order = service.createOrder(car.getVinCode(), client.getId());
        return new Fixture(order);
    }

    private Fixture diagnosedFixture(boolean withTask) {
        Fixture fixture = createdFixture();
        if (withTask) {
            service.addTasksToOrder(fixture.order().getId(), List.of(
                    new Task("Task", new BigDecimal("100.00"), new BigDecimal("100.00"), 30)));
        }
        RepairOrder diagnosed = service.diagnoseOrder(fixture.order().getId());
        return new Fixture(diagnosed);
    }

    private record Fixture(RepairOrder order) {}
}
