package org.example;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.Task;
import org.example.repository.CarRepository;
import org.example.repository.ClientRepository;
import org.example.repository.MechanicRepository;
import org.example.service.CarService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootApplication
public class CarServiceDemo implements CommandLineRunner {
    private CarService carService;
    private ClientRepository clientRepository;
    private CarRepository carRepository;
    private MechanicRepository mechanicRepository;
    private Environment environment;
    private TransactionTemplate transactionTemplate;

    public CarServiceDemo(
            CarService carService,
            ClientRepository clientRepository,
            CarRepository carRepository,
            MechanicRepository mechanicRepository,
            Environment environment,
            TransactionTemplate transactionTemplate
    ) {
        this.carService = carService;
        this.clientRepository = clientRepository;
        this.carRepository = carRepository;
        this.mechanicRepository = mechanicRepository;
        this.environment = environment;
        this.transactionTemplate = transactionTemplate;
    }

    public static void main(String[] args) {
        SpringApplication.run(CarServiceDemo.class, args);
    }

    @Override
    public void run(String... args) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("test")) {
            return;
        }

        System.out.println("=== Scenario 1: Load existing orders with tasks from PostgreSQL ===");
        transactionTemplate.executeWithoutResult(status -> {
            List<RepairOrder> existingOrders = carService.getAllOrders();
            System.out.println("Orders loaded from PostgreSQL: " + existingOrders.size());
            existingOrders.forEach(order -> System.out.println(
                    "Order " + order.getId()
                            + " - " + order.getStatus()
                            + ", tasks: " + order.getTasks().size()
            ));
        });

        Client client = clientRepository.findByPhone("555-0100").orElseGet(() -> {
            Client newClient = new Client();
            newClient.setName("Alex Morgan");
            newClient.setPhone("555-0100");
            return carService.registerClient(newClient);
        });

        Car car = carRepository.findById("DEMO-CAR-001").orElseGet(() -> {
            Car newCar = new Car();
            newCar.setVinCode("DEMO-CAR-001");
            newCar.setBrand("Toyota");
            newCar.setModel("Corolla");
            newCar.setYear(2022);
            newCar.setOwner(client);
            return carService.registerCar(newCar);
        });

        Mechanic mechanic = mechanicRepository.findByNameAndSpecialization("Jordan Lee", "Motor")
                .orElseGet(() -> {
                    Mechanic newMechanic = new Mechanic();
                    newMechanic.setName("Jordan Lee");
                    newMechanic.setSpecialization("Motor");
                    return carService.registerMechanic(newMechanic);
                });

        System.out.println("\n=== Scenario 2: Full repair order lifecycle ===");
        transactionTemplate.executeWithoutResult(status -> {
            RepairOrder order = carService.createOrder(car, client);
            RepairOrder orderWithTasks = carService.addTasksToOrder(order.getId(), List.of(
                    createTask("Oil change", "35.50", "10.00"),
                    createTask("Brake service", "120.00", "45.75")
            ));
            carService.assignMechanic(order.getId(), mechanic);
            carService.diagnoseOrder(order.getId());
            carService.approveOrder(order.getId());
            carService.startOrder(order.getId());

            orderWithTasks.getTasks().stream()
                    .map(Task::getId)
                    .forEach(taskId -> carService.completeTask(order.getId(), taskId));

            RepairOrder completedOrder = carService.completeOrder(order.getId());
            System.out.println("Completed order " + completedOrder.getId()
                    + ", commercial price: " + completedOrder.getCommercialPrice()
                    + ", completed at: " + completedOrder.getCompletedAt());
        });

        System.out.println("\n=== Scenario 3: Busy mechanic business rule check ===");
        demonstrateBusyMechanicConstraint(car, client);

        System.out.println("\n=== Scenario 4: Transaction rollback on invalid task batch ===");
        demonstrateBatchRollback(car, client);
    }

    private void demonstrateBusyMechanicConstraint(Car car, Client client) {
        Mechanic tempMechanic = new Mechanic();
        tempMechanic.setName("Taylor Brooks " + System.nanoTime());
        tempMechanic.setSpecialization("Diagnostics");
        Mechanic savedMechanic = carService.registerMechanic(tempMechanic);

        RepairOrder firstOrder = carService.createOrder(car, client);
        carService.addTasksToOrder(firstOrder.getId(), List.of(
                createTask("Engine diagnostics", "0.00", "30.00")
        ));
        carService.assignMechanic(firstOrder.getId(), savedMechanic);
        carService.diagnoseOrder(firstOrder.getId());
        carService.approveOrder(firstOrder.getId());
        carService.startOrder(firstOrder.getId());

        RepairOrder secondOrder = carService.createOrder(car, client);
        try {
            carService.assignMechanic(secondOrder.getId(), savedMechanic);
        } catch (RuntimeException exception) {
            System.out.println("Business rule enforced: " + exception.getMessage());
        }
    }

    private void demonstrateBatchRollback(Car car, Client client) {
        RepairOrder order = carService.createOrder(car, client);
        Task validTask = createTask("Valid task", "20.00", "10.00");
        Task invalidTask = createTask("Invalid task", "-1.00", "10.00");

        try {
            carService.addTasksToOrder(order.getId(), List.of(validTask, invalidTask));
        } catch (IllegalArgumentException exception) {
            long persistedTasks = carService.getTaskCount(order.getId());
            System.out.println("Batch rejected: " + exception.getMessage());
            System.out.println("Tasks persisted after rollback: " + persistedTasks);
        }
    }

    private Task createTask(String description, String detailPrice, String workPrice) {
        Task task = new Task();
        task.setDescription(description);
        task.setDetailPrice(new BigDecimal(detailPrice));
        task.setWorkPrice(new BigDecimal(workPrice));
        return task;
    }
}