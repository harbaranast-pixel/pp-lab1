package org.example.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CarServiceTest {
    private RepairOrderRepository orderRepository;
    private CarRepository carRepository;
    private ClientRepository clientRepository;
    private MechanicRepository mechanicRepository;
    private PriceCalculator priceCalculator;
    private CarService carService;
    private Client client;
    private Car car;

    @BeforeEach
    void setUp() {
        orderRepository = mock(RepairOrderRepository.class);
        carRepository = mock(CarRepository.class);
        clientRepository = mock(ClientRepository.class);
        mechanicRepository = mock(MechanicRepository.class);
        priceCalculator = mock(PriceCalculator.class);
        when(orderRepository.save(any(RepairOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        carService = new CarService(
                orderRepository, carRepository, clientRepository, mechanicRepository, priceCalculator);

        client = new Client();
        client.setId(1L);
        client.setName("Alex");
        client.setPhone("1372");

        car = new Car();
        car.setVinCode("VIN123");
        car.setBrand("Toyota");
        car.setModel("Camry");
        car.setYear(2020);
        car.setOwner(client);
    }

    @Test
    void createOrder_SavesRegisteredEntitiesAndCreatedStatus() {
        // Given
        when(carRepository.findById(car.getVinCode())).thenReturn(Optional.of(car));
        when(clientRepository.findById(client.getId())).thenReturn(Optional.of(client));

        // When
        RepairOrder order = carService.createOrder(car, client);

        // Then
        assertSame(car, order.getCar());
        assertSame(client, order.getClient());
        assertEquals(StatusOrder.CREATED, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void calculateCommercialOrderCost_ReturnsCalculatedPrice() {
        // Given
        RepairOrder order = orderWithTask(StatusOrder.CREATED, "100.00", "50.00", false);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(priceCalculator.calculateCommercialPrice(new BigDecimal("150.00")))
                .thenReturn(new BigDecimal("500.00"));

        // When
        BigDecimal commercialPrice = carService.calculateCommercialOrderCost(order.getId());

        // Then
        assertEquals(new BigDecimal("500.00"), commercialPrice);
    }

    @Test
    void completeOrder_StoresPriceCompletionTimeAndCompletedStatus() {
        // Given
        RepairOrder order = orderWithTask(StatusOrder.IN_PROGRESS, "100.00", "50.00", true);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(priceCalculator.calculateCommercialPrice(new BigDecimal("150.00")))
                .thenReturn(new BigDecimal("135.00"));

        // When
        RepairOrder completedOrder = carService.completeOrder(order.getId());

        // Then
        assertEquals(StatusOrder.COMPLETED, completedOrder.getStatus());
        assertEquals(new BigDecimal("135.00"), completedOrder.getCommercialPrice());
        assertNotNull(completedOrder.getCompletedAt());
        verify(orderRepository).save(order);
    }

    @Test
    void completeOrder_WithIncompleteTaskDoesNotSaveOrder() {
        // Given
        RepairOrder order = orderWithTask(StatusOrder.IN_PROGRESS, "100.00", "50.00", false);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.completeOrder(order.getId()));
        assertEquals(StatusOrder.IN_PROGRESS, order.getStatus());
        verify(orderRepository, never()).save(any(RepairOrder.class));
        verifyNoInteractions(priceCalculator);
    }

    @Test
    void addTasksToOrder_WithInvalidBatchDoesNotSaveAnyTask() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.CREATED);
        Task validTask = task("Valid task", "20.00", "10.00");
        Task invalidTask = task("Invalid task", "-1.00", "10.00");
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> carService.addTasksToOrder(order.getId(), List.of(validTask, invalidTask)));
        assertTrue(order.getTasks().isEmpty());
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void transactionalOperationsAreDeclaredTransactional() throws Exception {
        // Given / When
        Transactional addTasks = CarService.class
                .getMethod("addTasksToOrder", String.class, List.class)
                .getAnnotation(Transactional.class);
        Transactional completeOrder = CarService.class
                .getMethod("completeOrder", String.class)
                .getAnnotation(Transactional.class);

        // Then
        assertNotNull(addTasks);
        assertNotNull(completeOrder);
    }

    @Test
    void registerClient_WithDuplicatePhoneThrows() {
        // Given
        when(clientRepository.findByPhone(client.getPhone())).thenReturn(Optional.of(client));

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> carService.registerClient(client));
        verify(clientRepository, never()).save(any(Client.class));
    }

    @Test
    void diagnoseOrder_WithInvalidStatusThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.DIAGNOSED);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.diagnoseOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void approveOrder_WithInvalidStatusThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.CREATED);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.approveOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void approveOrder_WithoutTasksThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.DIAGNOSED);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.approveOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void startOrder_WithInvalidStatusThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.CREATED);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.startOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void startOrder_WithoutMechanicThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.APPROVED);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.startOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void startOrder_WhenMechanicHasAnotherActiveOrderThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.APPROVED);
        Mechanic mechanic = new Mechanic();
        mechanic.setId(7L);
        order.setMechanic(mechanic);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.existsByMechanic_IdAndStatusAndIdNot(
                mechanic.getId(), StatusOrder.IN_PROGRESS, order.getId())).thenReturn(true);

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.startOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void assignMechanic_WhenMechanicHasActiveOrderThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.CREATED);
        Mechanic mechanic = new Mechanic();
        mechanic.setId(7L);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(mechanicRepository.findById(mechanic.getId())).thenReturn(Optional.of(mechanic));
        when(orderRepository.existsByMechanic_IdAndStatusAndIdNot(
                mechanic.getId(), StatusOrder.IN_PROGRESS, order.getId())).thenReturn(true);

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.assignMechanic(order.getId(), mechanic));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void completeOrder_WithInvalidStatusThrows() {
        // Given
        RepairOrder order = orderWithTask(StatusOrder.CREATED, "100.00", "50.00", true);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.completeOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
        verifyNoInteractions(priceCalculator);
    }

    @Test
    void cancelOrder_WithInProgressStatusThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.IN_PROGRESS);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.cancelOrder(order.getId()));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @ParameterizedTest
    @EnumSource(value = StatusOrder.class, names = {"COMPLETED", "CANCELLED"})
    void updateOrder_WhenOrderIsNotModifiableThrows(StatusOrder status) {
        // Given
        RepairOrder order = orderWithTasklessStatus(status);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class, () -> carService.updateOrder(order));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void updateOrder_WithNullOrderThrows() {
        // Given
        RepairOrder order = null;

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> carService.updateOrder(order));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void updateOrder_WhenOrderDoesNotExistThrows() {
        // Given
        RepairOrder order = orderWithTasklessStatus(StatusOrder.CREATED);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.empty());

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> carService.updateOrder(order));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @ParameterizedTest
    @EnumSource(value = StatusOrder.class, names = {"COMPLETED", "CANCELLED"})
    void addTasksToOrder_WhenOrderIsNotModifiableThrows(StatusOrder status) {
        // Given
        RepairOrder order = orderWithTasklessStatus(status);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        // When / Then
        assertThrows(IllegalStateException.class,
                () -> carService.addTasksToOrder(order.getId(), List.of(task("Repair", "20.00", "10.00"))));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void registerCar_WithDuplicateVinThrows() {
        // Given
        when(carRepository.existsById(car.getVinCode())).thenReturn(true);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> carService.registerCar(car));
        verify(carRepository, never()).save(any(Car.class));
    }

    @Test
    void registerCar_WithUnregisteredOwnerThrows() {
        // Given
        when(carRepository.existsById(car.getVinCode())).thenReturn(false);
        when(clientRepository.findById(client.getId())).thenReturn(Optional.empty());

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> carService.registerCar(car));
        verify(carRepository, never()).save(any(Car.class));
    }

    @Test
    void registerCar_WithUnpersistedOwnerThrowsBeforeRepositoryLookup() {
        // Given
        client.setId(null);
        when(carRepository.existsById(car.getVinCode())).thenReturn(false);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> carService.registerCar(car));
        verify(clientRepository, never()).findById(any());
        verify(carRepository, never()).save(any(Car.class));
    }

    private RepairOrder orderWithTask(StatusOrder status, String detailPrice, String workPrice, boolean completed) {
        RepairOrder order = orderWithTasklessStatus(status);
        Task task = task("Repair", detailPrice, workPrice);
        task.setId(10L);
        task.setRepairOrder(order);
        task.setCompleted(completed);
        order.getTasks().add(task);
        return order;
    }

    private RepairOrder orderWithTasklessStatus(StatusOrder status) {
        RepairOrder order = new RepairOrder();
        order.setId("order-1");
        order.setCar(car);
        order.setClient(client);
        order.setStatus(status);
        order.setTasks(new ArrayList<>());
        return order;
    }

    private Task task(String description, String detailPrice, String workPrice) {
        Task task = new Task();
        task.setDescription(description);
        task.setDetailPrice(new BigDecimal(detailPrice));
        task.setWorkPrice(new BigDecimal(workPrice));
        return task;
    }
}
