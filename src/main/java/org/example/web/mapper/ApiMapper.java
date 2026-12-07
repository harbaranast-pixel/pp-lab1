package org.example.web.mapper;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.Task;
import org.example.web.dto.AddTasksRequest;
import org.example.web.dto.CarResponse;
import org.example.web.dto.ClientResponse;
import org.example.web.dto.CreateTaskRequest;
import org.example.web.dto.MechanicResponse;
import org.example.web.dto.RegisterClientRequest;
import org.example.web.dto.RegisterMechanicRequest;
import org.example.web.dto.RepairOrderResponse;
import org.example.web.dto.TaskResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApiMapper {

    public Client toClient(RegisterClientRequest request) {
        return new Client(request.name(), request.phone());
    }

    public Mechanic toMechanic(RegisterMechanicRequest request) {
        return new Mechanic(request.name(), request.specialization());
    }

    public Task toTask(CreateTaskRequest request) {
        return new Task(request.description(), request.detailPrice(), request.workPrice(), request.time());
    }

    public List<Task> toTasks(AddTasksRequest request) {
        return request.tasks().stream().map(this::toTask).toList();
    }

    public ClientResponse toResponse(Client client) {
        return new ClientResponse(client.getId(), client.getName(), client.getPhone());
    }

    public MechanicResponse toResponse(Mechanic mechanic) {
        return new MechanicResponse(mechanic.getId(), mechanic.getName(), mechanic.getSpecialization());
    }

    public CarResponse toResponse(Car car) {
        return new CarResponse(car.getVinCode(), car.getBrand(), car.getModel(),
                car.getYear(), car.getOwner().getId());
    }

    public TaskResponse toResponse(Task task) {
        return new TaskResponse(task.getId(), task.getDescription(), task.getDetailPrice(),
                task.getWorkPrice(), task.getTotalCost(), task.getTime(), task.isCompleted());
    }

    public RepairOrderResponse toResponse(RepairOrder order) {
        Long mechanicId = order.getMechanic() == null ? null : order.getMechanic().getId();
        List<TaskResponse> tasks = order.getTasks().stream().map(this::toResponse).toList();
        return new RepairOrderResponse(
                order.getId(),
                order.getCar().getVinCode(),
                order.getClient().getId(),
                mechanicId,
                order.getStatus(),
                order.calculateBaseCost(),
                order.getCommercialPrice(),
                order.getCompletedAt(),
                tasks);
    }
}