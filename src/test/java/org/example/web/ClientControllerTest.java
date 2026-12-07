package org.example.web;

import org.example.domain.Client;
import org.example.service.AutoRepairService;
import org.example.testutil.EntityTestUtils;
import org.example.web.mapper.ApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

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

class ClientControllerTest {
    private AutoRepairService autoRepairService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        autoRepairService = mock(AutoRepairService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ClientController(autoRepairService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerClient_returnsCreatedResponseAndLocation() throws Exception {
        Client client = client(7L);
        when(autoRepairService.registerClient(any(Client.class))).thenReturn(client);

        mockMvc.perform(post("/api/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alex Morgan",
                                  "phone": "555-0100"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/clients/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.phone").value("555-0100"));

        verify(autoRepairService).registerClient(argThat(
                registered -> registered.getName().equals("Alex Morgan")
                        && registered.getPhone().equals("555-0100")));
    }

    @Test
    void registerClient_rejectsInvalidRequestWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " ",
                                  "phone": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message")
                        .value(org.hamcrest.Matchers.contains("Client name cannot be blank.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'phone')].message")
                        .value(org.hamcrest.Matchers.contains("Client phone cannot be blank.")));

        verifyNoInteractions(autoRepairService);
    }

    @Test
    void findClientByPhone_returnsMatchingClient() throws Exception {
        when(autoRepairService.findClientByPhone("555-0100")).thenReturn(Optional.of(client(7L)));

        mockMvc.perform(get("/api/clients/search").param("phone", "555-0100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Alex Morgan"));

        verify(autoRepairService).findClientByPhone("555-0100");
    }

    @Test
    void findClientByPhone_returnsNotFoundWhenClientDoesNotExist() throws Exception {
        when(autoRepairService.findClientByPhone("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/clients/search").param("phone", "missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Client is not registered in this service."));
    }

    @Test
    void getClientById_returnsClientResponse() throws Exception {
        when(autoRepairService.getClientById(7L)).thenReturn(client(7L));

        mockMvc.perform(get("/api/clients/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.phone").value("555-0100"));

        verify(autoRepairService).getClientById(7L);
    }

    private static Client client(long id) {
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", id);
        return client;
    }
}
