package org.example.service;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AutoRepairServiceTest {
    private ClientService clientService;
    private CarService carService;
    private MechanicService mechanicService;
    private RepairOrderService repairOrderService;
    private AutoRepairService autoRepairService;

    @BeforeEach
    void setUp() {
        clientService = mock(ClientService.class);
        carService = mock(CarService.class);
        mechanicService = mock(MechanicService.class);
        repairOrderService = mock(RepairOrderService.class);
        autoRepairService = new AutoRepairService(
                clientService, carService, mechanicService, repairOrderService);
    }

    @Test
    void clientOperations_shouldDelegateToClientService() {
        // Given
        Client client = new Client("Alex Morgan", "555-0100");
        when(clientService.registerClient(client)).thenReturn(client);
        when(clientService.findById(1L)).thenReturn(Optional.of(client));
        when(clientService.getById(1L)).thenReturn(client);
        when(clientService.findByPhone("555-0100")).thenReturn(Optional.of(client));

        // When
        Client registeredClient = autoRepairService.registerClient(client);
        Optional<Client> foundById = autoRepairService.findClientById(1L);
        Client fetchedById = autoRepairService.getClientById(1L);
        Optional<Client> foundByPhone = autoRepairService.findClientByPhone("555-0100");

        // Then
        assertSame(client, registeredClient);
        assertEquals(Optional.of(client), foundById);
        assertSame(client, fetchedById);
        assertEquals(Optional.of(client), foundByPhone);
        verify(clientService).registerClient(client);
        verify(clientService).findById(1L);
        verify(clientService).getById(1L);
        verify(clientService).findByPhone("555-0100");
    }

    @Test
    void carOperations_shouldDelegateToCarService() {
        // Given
        Client owner = new Client("Alex Morgan", "555-0100");
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, owner);
        when(carService.registerCar(car)).thenReturn(car);
        when(carService.findByVin("VIN123")).thenReturn(Optional.of(car));
        when(carService.getByVin("VIN123")).thenReturn(car);

        // When
        Car registeredCar = autoRepairService.registerCar(car);
        Optional<Car> foundByVin = autoRepairService.findCarByVin("VIN123");
        Car fetchedByVin = autoRepairService.getCarByVin("VIN123");

        // Then
        assertSame(car, registeredCar);
        assertEquals(Optional.of(car), foundByVin);
        assertSame(car, fetchedByVin);
        verify(carService).registerCar(car);
        verify(carService).findByVin("VIN123");
        verify(carService).getByVin("VIN123");
    }

    @Test
    void mechanicOperations_shouldDelegateToMechanicService() {
        // Given
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        when(mechanicService.registerMechanic(mechanic)).thenReturn(mechanic);
        when(mechanicService.findById(7L)).thenReturn(Optional.of(mechanic));
        when(mechanicService.getById(7L)).thenReturn(mechanic);
        when(mechanicService.findByNameAndSpecialization("Jordan Lee", "Motor"))
                .thenReturn(Optional.of(mechanic));

        // When
        Mechanic registeredMechanic = autoRepairService.registerMechanic(mechanic);
        Optional<Mechanic> foundById = autoRepairService.findMechanicById(7L);
        Mechanic fetchedById = autoRepairService.getMechanicById(7L);
        Optional<Mechanic> foundByNameAndSpecialization =
                autoRepairService.findMechanicByNameAndSpecialization("Jordan Lee", "Motor");

        // Then
        assertSame(mechanic, registeredMechanic);
        assertEquals(Optional.of(mechanic), foundById);
        assertSame(mechanic, fetchedById);
        assertEquals(Optional.of(mechanic), foundByNameAndSpecialization);
        verify(mechanicService).registerMechanic(mechanic);
        verify(mechanicService).findById(7L);
        verify(mechanicService).getById(7L);
        verify(mechanicService).findByNameAndSpecialization("Jordan Lee", "Motor");
    }

    @Test
    void orderOperations_shouldDelegateToRepairOrderService() {
        // Given
        RepairOrder order = mock(RepairOrder.class);
        Task task = new Task("Oil change", BigDecimal.ZERO, BigDecimal.ZERO, 30);
        List<Task> tasks = List.of(task);
        List<RepairOrder> orders = List.of(order);
        BigDecimal commercialCost = new BigDecimal("50.00");
        when(repairOrderService.createOrder("VIN123", 1L)).thenReturn(order);
        when(repairOrderService.getOrder("order-1")).thenReturn(order);
        when(repairOrderService.getAllOrders()).thenReturn(orders);
        when(repairOrderService.getTaskCount("order-1")).thenReturn(1L);
        when(repairOrderService.calculateCommercialOrderCost("order-1")).thenReturn(commercialCost);
        when(repairOrderService.addTasksToOrder("order-1", tasks)).thenReturn(order);
        when(repairOrderService.diagnoseOrder("order-1")).thenReturn(order);
        when(repairOrderService.approveOrder("order-1")).thenReturn(order);
        when(repairOrderService.assignMechanic("order-1", 7L)).thenReturn(order);
        when(repairOrderService.startOrder("order-1")).thenReturn(order);
        when(repairOrderService.completeTask("order-1", 12L)).thenReturn(task);
        when(repairOrderService.cancelOrder("order-1")).thenReturn(order);
        when(repairOrderService.completeOrder("order-1")).thenReturn(order);

        // When
        RepairOrder createdOrder = autoRepairService.createOrder("VIN123", 1L);
        RepairOrder fetchedOrder = autoRepairService.getOrder("order-1");
        List<RepairOrder> foundOrders = autoRepairService.getAllOrders();
        long taskCount = autoRepairService.getTaskCount("order-1");
        BigDecimal calculatedCost = autoRepairService.calculateCommercialOrderCost("order-1");
        RepairOrder orderWithTasks = autoRepairService.addTasksToOrder("order-1", tasks);
        RepairOrder diagnosedOrder = autoRepairService.diagnoseOrder("order-1");
        RepairOrder approvedOrder = autoRepairService.approveOrder("order-1");
        RepairOrder assignedOrder = autoRepairService.assignMechanic("order-1", 7L);
        RepairOrder startedOrder = autoRepairService.startOrder("order-1");
        Task completedTask = autoRepairService.completeTask("order-1", 12L);
        RepairOrder cancelledOrder = autoRepairService.cancelOrder("order-1");
        RepairOrder completedOrder = autoRepairService.completeOrder("order-1");

        // Then
        assertSame(order, createdOrder);
        assertSame(order, fetchedOrder);
        assertSame(orders, foundOrders);
        assertEquals(1L, taskCount);
        assertEquals(commercialCost, calculatedCost);
        assertSame(order, orderWithTasks);
        assertSame(order, diagnosedOrder);
        assertSame(order, approvedOrder);
        assertSame(order, assignedOrder);
        assertSame(order, startedOrder);
        assertSame(task, completedTask);
        assertSame(order, cancelledOrder);
        assertSame(order, completedOrder);
        verify(repairOrderService).createOrder("VIN123", 1L);
        verify(repairOrderService).getOrder("order-1");
        verify(repairOrderService).getAllOrders();
        verify(repairOrderService).getTaskCount("order-1");
        verify(repairOrderService).calculateCommercialOrderCost("order-1");
        verify(repairOrderService).addTasksToOrder("order-1", tasks);
        verify(repairOrderService).diagnoseOrder("order-1");
        verify(repairOrderService).approveOrder("order-1");
        verify(repairOrderService).assignMechanic("order-1", 7L);
        verify(repairOrderService).startOrder("order-1");
        verify(repairOrderService).completeTask("order-1", 12L);
        verify(repairOrderService).cancelOrder("order-1");
        verify(repairOrderService).completeOrder("order-1");
    }
}
