package org.example.web;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.service.AutoRepairService;
import org.example.testutil.EntityTestUtils;
import org.example.web.mapper.ApiMapper;
import org.example.exception.BusinessRuleViolationException;
import org.example.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RepairOrderControllerTest {
    private AutoRepairService autoRepairService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        autoRepairService = mock(AutoRepairService.class);
        RepairOrderController controller = new RepairOrderController(autoRepairService, new ApiMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createOrder_shouldReturn201AndOrderJson() throws Exception {
        // Given
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", 1L);
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, client);
        RepairOrder order = new RepairOrder(car, client);
        EntityTestUtils.setField(order, "id", "order-1");
        when(autoRepairService.createOrder("VIN123", 1L)).thenReturn(order);

        String requestJson = """
                {
                  "carVin": "VIN123",
                  "clientId": 1
                }
                """;

        // When / Then
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/orders/order-1"))
                .andExpect(jsonPath("$.id").value("order-1"))
                .andExpect(jsonPath("$.carVin").value("VIN123"))
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test
    void createOrder_shouldReturn400WhenRequestIsInvalid() throws Exception {
        // Given
        String invalidJson = """
                {
                  "carVin": " ",
                  "clientId": null
                }
                """;

        // When / Then
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors[?(@.field == 'carVin')].message")
                        .value(org.hamcrest.Matchers.contains("Car VIN is required.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'clientId')].message")
                        .value(org.hamcrest.Matchers.contains("Client ID is required.")));

        verifyNoInteractions(autoRepairService);
    }

    @Test
    void createOrder_shouldReturn400WhenBodyIsMalformed() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Malformed JSON request body."));

        verifyNoInteractions(autoRepairService);
    }

    @Test
    void addTasks_shouldConvertRequestTasksBeforeCallingService() throws Exception {
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", 1L);
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, client);
        RepairOrder order = new RepairOrder(car, client);
        EntityTestUtils.setField(order, "id", "order-1");
        when(autoRepairService.addTasksToOrder(eq("order-1"), anyList())).thenReturn(order);

        mockMvc.perform(post("/api/orders/order-1/tasks/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tasks": [
                                    {
                                      "description": "Oil change",
                                      "detailPrice": 12.50,
                                      "workPrice": 7.50,
                                      "time": 30
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated());

        verify(autoRepairService).addTasksToOrder(eq("order-1"), argThat(tasks ->
                tasks.size() == 1
                        && tasks.get(0).getDescription().equals("Oil change")
                && tasks.get(0).getDetailPrice().compareTo(new BigDecimal("12.50")) == 0
                && tasks.get(0).getWorkPrice().compareTo(new BigDecimal("7.50")) == 0
                        && tasks.get(0).getTime() == 30));
    }

    @Test
    void addTasks_shouldRejectInvalidNestedTask() throws Exception {
        mockMvc.perform(post("/api/orders/order-1/tasks/batch")                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tasks": [
                                    {
                                      "description": " ",
                                      "detailPrice": -1,
                                      "workPrice": 0,
                                      "time": -1
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));

        verifyNoInteractions(autoRepairService);
    }

    @Test
    void addSingleTask_shouldReturn201AndConvertTask() throws Exception {
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", 1L);
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, client);
        RepairOrder order = new RepairOrder(car, client);
        EntityTestUtils.setField(order, "id", "order-1");
        when(autoRepairService.addTasksToOrder(eq("order-1"), anyList())).thenReturn(order);

        mockMvc.perform(post("/api/orders/order-1/tasks")                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "description": "Wheel alignment",
                              "detailPrice": 0.00,
                              "workPrice": 20.00,
                              "time": 45
                            }
                            """))
                .andExpect(status().isCreated());

        verify(autoRepairService).addTasksToOrder(eq("order-1"), argThat(tasks ->
                tasks.size() == 1
                        && tasks.get(0).getDescription().equals("Wheel alignment")
                        && tasks.get(0).getTime() == 45));
    }

    @Test
    void getOrder_shouldReturn404WhenOrderDoesNotExist() throws Exception {
        // Given
        when(autoRepairService.getOrder("missing-id"))
                .thenThrow(new ResourceNotFoundException("Order is not found:missing-id"));

        // When / Then
        mockMvc.perform(get("/api/orders/missing-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order is not found:missing-id"));
    }

    @Test
    void approveOrder_shouldReturn409WhenTransitionIsInvalid() throws Exception {
        // Given
        when(autoRepairService.approveOrder("order-1"))
                .thenThrow(new BusinessRuleViolationException("Invalid transition: Only diagnosed orders can be approved."));

        // When / Then
        mockMvc.perform(post("/api/orders/order-1/approve"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Invalid transition: Only diagnosed orders can be approved."));
    }

    @Test
    void getOrders_shouldFilterByApprovedStatus() throws Exception {
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", 1L);
        RepairOrder order = new RepairOrder(
                new Car("VIN123", "Toyota", "Camry", 2020, client), client);
        EntityTestUtils.setField(order, "id", "order-1");
        order.addTasks(List.of(new Task("Oil change", new BigDecimal("300.00"),
                new BigDecimal("200.00"), 30)));
        order.diagnose();
        order.approve();
        when(autoRepairService.getOrders(StatusOrder.APPROVED)).thenReturn(List.of(order));

        mockMvc.perform(get("/api/orders").param("status", "APPROVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("order-1"))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(autoRepairService).getOrders(StatusOrder.APPROVED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC", "completed", "IN PROGRESS"})
    void getOrders_shouldRejectInvalidStatus(String status) throws Exception {
        mockMvc.perform(get("/api/orders").param("status", status))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(autoRepairService);
    }
}