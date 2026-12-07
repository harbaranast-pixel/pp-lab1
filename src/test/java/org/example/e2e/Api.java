package org.example.e2e;

import org.example.web.dto.CarResponse;
import org.example.web.dto.ClientResponse;
import org.example.web.dto.MechanicResponse;
import org.example.web.dto.RepairOrderResponse;
import org.example.web.dto.TaskResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Api {
    private final RestTestClient client;

    public Api(int port) {
        client = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    public <T> T get(String uri, Class<T> type) {
        return client.get().uri(uri).accept(MediaType.APPLICATION_JSON)
                .exchange().expectStatus().isOk()
                .expectBody(type).returnResult().getResponseBody();
    }

    public <T> T post(String uri, Object body, Class<T> type) {
        return client.post().uri(uri).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON).body(body).exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(type).returnResult().getResponseBody();
    }

    public <T> T put(String uri, Object body, Class<T> type) {
        return client.put().uri(uri).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON).body(body).exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(type).returnResult().getResponseBody();
    }

    public RestTestClient.ResponseSpec exchangeGet(String uri) {
        return client.get().uri(uri).accept(MediaType.APPLICATION_JSON).exchange();
    }

    public RestTestClient.ResponseSpec exchangePost(String uri, Object body) {
        return client.post().uri(uri).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON).body(body).exchange();
    }

    public RestTestClient.ResponseSpec exchangePut(String uri, Object body) {
        return client.put().uri(uri).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON).body(body).exchange();
    }

    public void assertProblemDetail(RestTestClient.ResponseSpec response, HttpStatus status) {
        response.expectStatus().isEqualTo(status)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(ProblemDetail.class);
    }

    public void assertProblemDetail(RestTestDetail detail) {
        detail.response().expectStatus().isEqualTo(detail.status())
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(ProblemDetail.class);
    }

    public record RestTestDetail(RestTestClient.ResponseSpec response, HttpStatus status) {}

    public ClientResponse registerClient() {
        String unique = UUID.randomUUID().toString();
        return post("/api/clients",
                Map.of("name", "Client " + unique, "phone", "phone-" + unique),
                ClientResponse.class);
    }

    public CarResponse registerCar(ClientResponse client, String vinPrefix) {
        String vin = vinPrefix + "-" + UUID.randomUUID();
        return post("/api/cars", Map.of(
                "vinCode", vin,
                "brand", "Brand",
                "model", "Model",
                "year", 2020,
                "ownerId", client.id()), CarResponse.class);
    }

    public MechanicResponse registerMechanic() {
        String unique = UUID.randomUUID().toString();
        return post("/api/mechanics", Map.of(
                "name", "Mechanic " + unique,
                "specialization", "Engine"), MechanicResponse.class);
    }

    public RepairOrderResponse createOrder(ClientResponse client, CarResponse car) {
        return post("/api/orders", Map.of(
                "carVin", car.vinCode(),
                "clientId", client.id()), RepairOrderResponse.class);
    }

    public RepairOrderResponse approvedOrder(BigDecimal detailPrice, BigDecimal workPrice, int time) {
        ClientResponse client = registerClient();
        CarResponse car = registerCar(client, "VIN");
        MechanicResponse mechanic = registerMechanic();
        RepairOrderResponse order = createOrder(client, car);
        order = post("/api/orders/" + order.id() + "/tasks/batch", Map.of("tasks", List.of(Map.of(
                "description", "Major service",
                "detailPrice", detailPrice,
                "workPrice", workPrice,
                "time", time))), RepairOrderResponse.class);
        post("/api/orders/" + order.id() + "/diagnose", Map.of(), RepairOrderResponse.class);
        post("/api/orders/" + order.id() + "/mechanic",
                Map.of("mechanicId", mechanic.id()), RepairOrderResponse.class);
        return post("/api/orders/" + order.id() + "/approve", Map.of(), RepairOrderResponse.class);
    }

    public RepairOrderResponse approvedOrder() {
        return approvedOrder(new BigDecimal("6000.00"), new BigDecimal("6000.00"), 300);
    }

    public RepairOrderResponse startedOrder(BigDecimal detailPrice, BigDecimal workPrice, int time) {
        RepairOrderResponse approved = approvedOrder(detailPrice, workPrice, time);
        return post("/api/orders/" + approved.id() + "/start", Map.of(), RepairOrderResponse.class);
    }

    public RepairOrderResponse completedOrder(BigDecimal detailPrice, BigDecimal workPrice, int time) {
        RepairOrderResponse started = startedOrder(detailPrice, workPrice, time);
        RepairOrderResponse completed = completeAllTasks(started);
        return post("/api/orders/" + completed.id() + "/complete", Map.of(), RepairOrderResponse.class);
    }

    public RepairOrderResponse completeAllTasks(RepairOrderResponse order) {
        for (TaskResponse task : order.tasks()) {
            post("/api/orders/" + order.id() + "/tasks/" + task.id() + "/complete",
                    Map.of(), TaskResponse.class);
        }
        return get("/api/orders/" + order.id(), RepairOrderResponse.class);
    }
}
