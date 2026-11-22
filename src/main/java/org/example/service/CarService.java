package org.example.service;

import org.example.Constants;
import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.pricing.PriceCalculator;
import org.example.repository.CarRepository;
import org.example.repository.ClientRepository;
import org.example.repository.MechanicRepository;
import org.example.repository.RepairOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CarService {
    private RepairOrderRepository orderRepository;
    private CarRepository carRepository;
    private ClientRepository clientRepository;
    private MechanicRepository mechanicRepository;
    private PriceCalculator priceCalculator;

    public CarService(
            RepairOrderRepository orderRepository,
            CarRepository carRepository,
            ClientRepository clientRepository,
            MechanicRepository mechanicRepository,
            PriceCalculator priceCalculator
    ) {
        this.orderRepository = orderRepository;
        this.carRepository = carRepository;
        this.clientRepository = clientRepository;
        this.mechanicRepository = mechanicRepository;
        this.priceCalculator = priceCalculator;
    }

    @Transactional
    public Client registerClient(Client client) {
        validateClient(client);
        if (clientRepository.findByPhone(client.getPhone()).isPresent()) {
            throw new IllegalArgumentException("Client with this phone is already registered in the service.");
        }
        return clientRepository.save(client);
    }

    @Transactional
    public Car registerCar(Car car) {
        validateCar(car);
        if (carRepository.existsById(car.getVinCode())) {
            throw new IllegalArgumentException("Car with this VIN is already registered in the service.");
        }
        if (car.getOwner().getId() == null) {
            throw new IllegalArgumentException("Car owner is not registered in this service.");
        }
        clientRepository.findById(car.getOwner().getId())
                .orElseThrow(() -> new IllegalArgumentException("Car owner is not registered in this service."));
        return carRepository.save(car);
    }

    @Transactional
    public Mechanic registerMechanic(Mechanic mechanic) {
        validateMechanic(mechanic);
        return mechanicRepository.save(mechanic);
    }

    @Transactional
    public RepairOrder createOrder(Car car, Client client) {
        if (car == null || car.getVinCode() == null) {
            throw new IllegalArgumentException("Cannot create order: Car is not registered in this service.");
        }
        if (client == null || client.getId() == null) {
            throw new IllegalArgumentException("Cannot create order: Client is not registered in this service.");
        }

        Car registeredCar = carRepository.findById(car.getVinCode())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cannot create order: Car is not registered in this service."));
        Client registeredClient = clientRepository.findById(client.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cannot create order: Client is not registered in this service."));

        RepairOrder order = new RepairOrder();
        order.setCar(registeredCar);
        order.setClient(registeredClient);
        order.setStatus(StatusOrder.CREATED);
        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public RepairOrder getOrder(String id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order is not found:" + id));
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> getAllOrders() {
        return orderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public long getTaskCount(String orderId) {
        return getOrder(orderId).getTasks().stream().count();
    }

    @Transactional
    public RepairOrder updateOrder(RepairOrder order) {
        if (order == null || order.getId() == null) {
            throw new IllegalArgumentException("Order is not found.");
        }
        RepairOrder existingOrder = orderRepository.findById(order.getId())
                .orElseThrow(() -> new IllegalArgumentException("Order is not found:" + order.getId()));
        validateOrderModifiable(existingOrder);
        validateOrderModifiable(order);
        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateCommercialOrderCost(String orderId) {
        RepairOrder order = getOrder(orderId);
        return priceCalculator.calculateCommercialPrice(calculateTotalCost(order));
    }

    @Transactional
    public RepairOrder diagnoseOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        requireStatus(order, StatusOrder.CREATED,
                "Invalid transition: Only created orders can be diagnosed.");
        order.setStatus(StatusOrder.DIAGNOSED);
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder approveOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        requireStatus(order, StatusOrder.DIAGNOSED,
                "Invalid transition: Only diagnosed orders can be approved.");
        if (order.getTasks().isEmpty()) {
            throw new IllegalStateException("An order must have at least one task before it can be approved");
        }
        order.setStatus(StatusOrder.APPROVED);
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder assignMechanic(String orderId, Mechanic mechanic) {
        RepairOrder order = getOrder(orderId);
        validateOrderModifiable(order);
        if (mechanic == null) {
            if (order.getStatus() == StatusOrder.IN_PROGRESS) {
                throw new IllegalArgumentException("An active order must have an appointed mechanic");
            }
            order.setMechanic(null);
            return orderRepository.save(order);
        }
        if (mechanic.getId() == null) {
            throw new IllegalArgumentException("A registered mechanic must be appointed.");
        }
        Mechanic registeredMechanic = mechanicRepository.findById(mechanic.getId())
                .orElseThrow(() -> new IllegalArgumentException("Mechanic is not registered in this service."));
        if (orderRepository.existsByMechanic_IdAndStatusAndIdNot(
                registeredMechanic.getId(), StatusOrder.IN_PROGRESS, orderId)) {
            throw new IllegalStateException("A mechanic cannot work on two active orders at the same time.");
        }
        order.setMechanic(registeredMechanic);
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder startOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        requireStatus(order, StatusOrder.APPROVED, "An order must be approved before it can start");
        if (order.getMechanic() == null || order.getMechanic().getId() == null) {
            throw new IllegalStateException("A mechanic must be appointed before an order can start");
        }
        if (orderRepository.existsByMechanic_IdAndStatusAndIdNot(
                order.getMechanic().getId(), StatusOrder.IN_PROGRESS, orderId)) {
            throw new IllegalStateException("A mechanic cannot work on two active orders at the same time.");
        }
        order.setStatus(StatusOrder.IN_PROGRESS);
        return orderRepository.save(order);
    }

    @Transactional
    public Task completeTask(String orderId, Long taskId) {
        RepairOrder order = getOrder(orderId);
        requireStatus(order, StatusOrder.IN_PROGRESS, "Only in-progress orders can have tasks completed.");
        Task task = order.getTasks().stream()
                .filter(candidate -> candidate.getId() != null && candidate.getId().equals(taskId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Task is not found in order: " + taskId));
        task.setCompleted(true);
        orderRepository.save(order);
        return task;
    }

    @Transactional
    public RepairOrder cancelOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        if (order.getStatus() == StatusOrder.COMPLETED || order.getStatus() == StatusOrder.CANCELLED) {
            throw new IllegalStateException("Cannot cancel an already completed or cancelled order.");
        }
        if (order.getStatus() == StatusOrder.IN_PROGRESS) {
            throw new IllegalStateException("Cannot cancel an order that is already in progress.");
        }
        order.setStatus(StatusOrder.CANCELLED);
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder addTasksToOrder(String orderId, List<Task> tasks) {
        RepairOrder order = getOrder(orderId);
        validateOrderModifiable(order);
        if (tasks == null) {
            throw new IllegalArgumentException("Task list cannot be null.");
        }
        if (tasks.stream().distinct().count() != tasks.size()) {
            throw new IllegalArgumentException("A task cannot appear more than once in a batch.");
        }

        tasks.stream().forEach(this::validateTask);
        tasks.stream().forEach(task -> {
            task.setRepairOrder(order);
            order.getTasks().add(task);
        });
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder completeOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        requireStatus(order, StatusOrder.IN_PROGRESS, "Only in-progress orders can be completed.");
        if (order.getTasks().isEmpty() || order.getTasks().stream().anyMatch(task -> !task.isCompleted())) {
            throw new IllegalStateException("All tasks must be completed before the order can be completed");
        }
        order.setCommercialPrice(priceCalculator.calculateCommercialPrice(calculateTotalCost(order)));
        order.setCompletedAt(LocalDateTime.now());
        order.setStatus(StatusOrder.COMPLETED);
        return orderRepository.save(order);
    }

    private BigDecimal calculateTotalCost(RepairOrder order) {
        return order.getTasks().stream()
                .map(task -> task.getDetailPrice().add(task.getWorkPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void validateClient(Client client) {
        if (client == null || client.getName() == null || client.getName().isBlank()
                || client.getPhone() == null || client.getPhone().isBlank()) {
            throw new IllegalArgumentException("Client name and phone cannot be blank.");
        }
    }

    private void validateCar(Car car) {
        if (car == null || car.getVinCode() == null || car.getVinCode().isBlank()) {
            throw new IllegalArgumentException("VIN code cannot be empty.");
        }
        if (car.getBrand() == null || car.getBrand().isBlank()) {
            throw new IllegalArgumentException("Brand cannot be blank.");
        }
        if (car.getModel() == null || car.getModel().isBlank()) {
            throw new IllegalArgumentException("Model cannot be blank.");
        }
        if (car.getYear() < Constants.MIN_MANUFACTURING_YEAR) {
            throw new IllegalArgumentException("Year is invalid.");
        }
        if (car.getOwner() == null) {
            throw new IllegalArgumentException("Car must have an owner.");
        }
    }

    private void validateMechanic(Mechanic mechanic) {
        if (mechanic == null || mechanic.getName() == null || mechanic.getName().isBlank()) {
            throw new IllegalArgumentException("Mechanic's name cannot be blank.");
        }
        if (mechanic.getSpecialization() == null || mechanic.getSpecialization().isBlank()) {
            throw new IllegalArgumentException("Mechanic's specialization cannot be blank.");
        }
    }

    private void validateTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Cannot add a null task.");
        }
        if (task.getId() != null) {
            throw new IllegalArgumentException("Only new tasks can be added to an order.");
        }
        if (task.getDescription() == null || task.getDescription().isBlank()) {
            throw new IllegalArgumentException("Description cannot be blank.");
        }
        if (task.getDetailPrice() == null || task.getDetailPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Detail price cannot be null or negative.");
        }
        if (task.getWorkPrice() == null || task.getWorkPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Work price cannot be null or negative.");
        }
        if (task.getTime() < 0) {
            throw new IllegalArgumentException("Time cannot be negative.");
        }
    }

    private void validateOrderModifiable(RepairOrder order) {
        if (order.getStatus() == StatusOrder.COMPLETED || order.getStatus() == StatusOrder.CANCELLED) {
            throw new IllegalStateException("Cannot modify a completed or cancelled order.");
        }
    }

    private void requireStatus(RepairOrder order, StatusOrder expected, String message) {
        if (order.getStatus() != expected) {
            throw new IllegalStateException(message);
        }
    }
}
