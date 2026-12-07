package org.example.web;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.service.AutoRepairService;
import org.example.testutil.EntityTestUtils;
import org.example.web.mapper.ApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CarControllerTest {
    private AutoRepairService autoRepairService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        autoRepairService = mock(AutoRepairService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CarController(autoRepairService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerCar_returnsCreatedResponseAndLocation() throws Exception {
        Client owner = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(owner, "id", 1L);
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, owner);
        when(autoRepairService.registerCar("VIN123", "Toyota", "Camry", 2020, 1L)).thenReturn(car);

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vinCode": "VIN123",
                                  "brand": "Toyota",
                                  "model": "Camry",
                                  "year": 2020,
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/cars/VIN123"))
                .andExpect(jsonPath("$.vinCode").value("VIN123"))
                .andExpect(jsonPath("$.ownerId").value(1));

        verify(autoRepairService).registerCar("VIN123", "Toyota", "Camry", 2020, 1L);
    }

    @Test
    void registerCar_rejectsInvalidRequestWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vinCode": " ",
                                  "brand": "",
                                  "model": "Camry",
                                  "year": 2020,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'vinCode')].message")
                        .value(org.hamcrest.Matchers.contains("VIN code cannot be empty.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'brand')].message")
                        .value(org.hamcrest.Matchers.contains("Brand cannot be blank.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'ownerId')].message")
                        .value(org.hamcrest.Matchers.contains("Car owner ID is required.")));

        verifyNoInteractions(autoRepairService);
    }

    @Test
    void getCarByVin_returnsCarResponse() throws Exception {
        Client owner = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(owner, "id", 1L);
        when(autoRepairService.getCarByVin("VIN123"))
                .thenReturn(new Car("VIN123", "Toyota", "Camry", 2020, owner));

        mockMvc.perform(get("/api/cars/VIN123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vinCode").value("VIN123"))
                .andExpect(jsonPath("$.brand").value("Toyota"))
                .andExpect(jsonPath("$.ownerId").value(1));

        verify(autoRepairService).getCarByVin("VIN123");
    }
}
