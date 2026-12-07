package org.example.web;

import org.example.domain.Mechanic;
import org.example.service.AutoRepairService;
import org.example.testutil.EntityTestUtils;
import org.example.web.mapper.ApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MechanicControllerTest {
    private AutoRepairService autoRepairService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        autoRepairService = mock(AutoRepairService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MechanicController(autoRepairService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerMechanic_returnsCreatedResponseAndLocation() throws Exception {
        Mechanic mechanic = mechanic(12L);
        when(autoRepairService.registerMechanic(any(Mechanic.class))).thenReturn(mechanic);

        mockMvc.perform(post("/api/mechanics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taylor Smith",
                                  "specialization": "Engine"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/mechanics/12"))
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.specialization").value("Engine"));

        verify(autoRepairService).registerMechanic(argThat(
                registered -> registered.getName().equals("Taylor Smith")
                        && registered.getSpecialization().equals("Engine")));
    }

    @Test
    void registerMechanic_rejectsInvalidRequestWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/mechanics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "specialization": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message")
                        .value(org.hamcrest.Matchers.contains("Mechanic's name cannot be blank.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'specialization')].message")
                        .value(org.hamcrest.Matchers.contains("Mechanic's specialization cannot be blank.")));

        verifyNoInteractions(autoRepairService);
    }

    @Test
    void getMechanicById_returnsMechanicResponse() throws Exception {
        when(autoRepairService.getMechanicById(12L)).thenReturn(mechanic(12L));

        mockMvc.perform(get("/api/mechanics/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.name").value("Taylor Smith"));

        verify(autoRepairService).getMechanicById(12L);
    }

    private static Mechanic mechanic(long id) {
        Mechanic mechanic = new Mechanic("Taylor Smith", "Engine");
        EntityTestUtils.setField(mechanic, "id", id);
        return mechanic;
    }
}
