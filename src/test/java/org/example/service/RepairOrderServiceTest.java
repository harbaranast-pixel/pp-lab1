package org.example.service;

import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.StatusOrder;
import org.example.domain.Task;
import org.example.pricing.PriceCalculator;
import org.example.repository.RepairOrderRepository;
import org.example.exception.BusinessRuleViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.testutil.EntityTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RepairOrderServiceTest {
    private RepairOrderRepository orderRepository;
    private CarService carService;
    private ClientService clientService;
    private MechanicService mechanicService;
    private PriceCalculator priceCalculator;
    private RepairOrderService repairOrderService;

    @BeforeEach
    void setUp() {
        orderRepository = mock(RepairOrderRepository.class);
        carService = mock(CarService.class);
        clientService = mock(ClientService.class);
        mechanicService = mock(MechanicService.class);
        priceCalculator = mock(PriceCalculator.class);
        repairOrderService = new RepairOrderService(
                orderRepository, carService, clientService, mechanicService, priceCalculator);
        when(orderRepository.save(any(RepairOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Client newClient() {
        Client client = new Client("Alex Morgan", "555-0100");
        EntityTestUtils.setField(client, "id", 1L);
        return client;
    }

    private Car newCar(Client client) {
        return new Car("VIN123", "Toyota", "Camry", 2020, client);
    }

    private Task newTask() {
        return new Task("Oil change", new BigDecimal("25.00"), new BigDecimal("10.00"), 30);
    }

    private RepairOrder createdOrder() {
        Client client = newClient();
        RepairOrder order = new RepairOrder(newCar(client), client);
        EntityTestUtils.setField(order, "id", "order-1");
        return order;
    }

    private RepairOrder orderWithTasks() {
        RepairOrder order = createdOrder();
        order.addTasks(List.of(newTask()));
        return order;
    }

    private RepairOrder approvedOrder() {
        RepairOrder order = orderWithTasks();
        order.diagnose();
        order.approve();
        return order;
    }

    private RepairOrder inProgressOrder(boolean taskCompleted) {
        RepairOrder order = approvedOrder();
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        EntityTestUtils.setField(mechanic, "id", 7L);
        order.assignMechanic(mechanic);
        order.start();
        Task task = order.getTasks().get(0);
        EntityTestUtils.setField(task, "id", 12L);
        if (taskCompleted) {
            task.markCompleted();
        }
        return order;
    }

    private void stubOrder(RepairOrder order) {
        when(orderRepository.findById("order-1")).thenReturn(Optional.of(order));
    }

    @Test
    void createOrder_shouldSaveCreatedOrderForFoundCarAndClient() {
        // Given
        Client client = newClient();
        Car car = newCar(client);
        when(carService.findByVin("VIN123")).thenReturn(Optional.of(car));
        when(clientService.findById(1L)).thenReturn(Optional.of(client));

        // When
        RepairOrder order = repairOrderService.createOrder("VIN123", 1L);

        // Then
        assertSame(car, order.getCar());
        assertSame(client, order.getClient());
        assertEquals(StatusOrder.CREATED, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void createOrder_shouldRejectUnknownCarWithoutSaving() {
        // Given
        when(carService.findByVin("VIN-UNKNOWN")).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> repairOrderService.createOrder("VIN-UNKNOWN", 1L));

        // Then
        assertEquals("Cannot create order: Car is not registered in this service.", exception.getMessage());
        verifyNoInteractions(clientService);
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void createOrder_shouldRejectUnknownClientWithoutSaving() {
        // Given
        Client client = newClient();
        when(carService.findByVin("VIN123")).thenReturn(Optional.of(newCar(client)));
        when(clientService.findById(1L)).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> repairOrderService.createOrder("VIN123", 1L));

        // Then
        assertEquals("Cannot create order: Client is not registered in this service.", exception.getMessage());
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void createOrder_shouldRejectNullCarVinWithoutSaving() {
        // Given / When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> repairOrderService.createOrder(null, 1L));

        // Then
        assertEquals("Cannot create order: Car is not registered in this service.", exception.getMessage());
        verifyNoInteractions(carService, clientService);
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void createOrder_shouldRejectNullClientIdWithoutSaving() {
        // Given
        when(carService.findByVin("VIN123"))
                .thenReturn(Optional.of(newCar(newClient())));

        // When
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> repairOrderService.createOrder("VIN123", null));

        // Then
        assertEquals("Cannot create order: Client is not registered in this service.", exception.getMessage());
        verify(clientService, never()).findById(any());
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void getOrder_shouldThrowWhenOrderIsNotFound() {
        // Given
        when(orderRepository.findById("order-1")).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> repairOrderService.getOrder("order-1"));

        // Then
        assertEquals("Order is not found:order-1", exception.getMessage());
    }

    @Test
    void getAllOrders_shouldDelegateToRepository() {
        // Given
        List<RepairOrder> orders = List.of(createdOrder());
        when(orderRepository.findAll()).thenReturn(orders);

        // When
        List<RepairOrder> foundOrders = repairOrderService.getAllOrders();

        // Then
        assertSame(orders, foundOrders);
        verify(orderRepository).findAll();
    }

    @Test
    void getTaskCount_shouldReturnNumberOfTasksFromLoadedOrder() {
        // Given
        RepairOrder order = orderWithTasks();
        stubOrder(order);

        // When
        long taskCount = repairOrderService.getTaskCount("order-1");

        // Then
        assertEquals(1L, taskCount);
        verify(orderRepository).findById("order-1");
    }

    @Test
    void diagnoseOrder_shouldTransitionAndSave() {
        // Given
        RepairOrder order = createdOrder();
        stubOrder(order);

        // When
        RepairOrder diagnosedOrder = repairOrderService.diagnoseOrder("order-1");

        // Then
        assertEquals(StatusOrder.DIAGNOSED, diagnosedOrder.getStatus());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void diagnoseOrder_shouldNotSaveWhenDomainRejectsTransition() {
        // Given
        RepairOrder order = orderWithTasks();
        order.diagnose();
        stubOrder(order);

        // When / Then
        assertThrows(BusinessRuleViolationException.class, () -> repairOrderService.diagnoseOrder("order-1"));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void approveOrder_shouldTransitionAndSave() {
        // Given
        RepairOrder order = orderWithTasks();
        order.diagnose();
        stubOrder(order);

        // When
        RepairOrder approvedOrder = repairOrderService.approveOrder("order-1");

        // Then
        assertEquals(StatusOrder.APPROVED, approvedOrder.getStatus());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void approveOrder_shouldNotSaveWhenDomainRejectsTransition() {
        // Given
        RepairOrder order = createdOrder();
        stubOrder(order);

        // When / Then
        assertThrows(BusinessRuleViolationException.class, () -> repairOrderService.approveOrder("order-1"));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void cancelOrder_shouldTransitionAndSave() {
        // Given
        RepairOrder order = createdOrder();
        stubOrder(order);

        // When
        RepairOrder cancelledOrder = repairOrderService.cancelOrder("order-1");

        // Then
        assertEquals(StatusOrder.CANCELLED, cancelledOrder.getStatus());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void cancelOrder_shouldNotSaveWhenDomainRejectsTransition() {
        // Given
        RepairOrder order = inProgressOrder(false);
        stubOrder(order);

        // When / Then
        assertThrows(BusinessRuleViolationException.class, () -> repairOrderService.cancelOrder("order-1"));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void addTasksToOrder_shouldAddTasksAndSave() {
        // Given
        RepairOrder order = createdOrder();
        Task task = newTask();
        stubOrder(order);

        // When
        RepairOrder updatedOrder = repairOrderService.addTasksToOrder("order-1", List.of(task));

        // Then
        assertSame(order, updatedOrder);
        assertEquals(List.of(task), order.getTasks());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void addTasksToOrder_shouldNotSaveWhenDomainRejectsTasks() {
        // Given
        RepairOrder order = createdOrder();
        stubOrder(order);

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> repairOrderService.addTasksToOrder("order-1", null));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void completeTask_shouldCompleteAndSaveOrder() {
        // Given
        RepairOrder order = inProgressOrder(false);
        stubOrder(order);

        // When
        Task completedTask = repairOrderService.completeTask("order-1", 12L);

        // Then
        assertSame(order.getTasks().get(0), completedTask);
        assertTrue(completedTask.isCompleted());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void completeTask_shouldNotSaveWhenDomainRejectsTransition() {
        // Given
        RepairOrder order = createdOrder();
        stubOrder(order);

        // When / Then
        assertThrows(BusinessRuleViolationException.class,
                () -> repairOrderService.completeTask("order-1", 12L));
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void assignMechanic_shouldLoadMechanicThroughServiceAndSave() {
        // Given
        RepairOrder order = createdOrder();
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        EntityTestUtils.setField(mechanic, "id", 7L);
        stubOrder(order);
        when(mechanicService.getById(7L)).thenReturn(mechanic);
        when(orderRepository.existsByMechanic_IdAndStatusAndIdNot(7L, StatusOrder.IN_PROGRESS, "order-1"))
                .thenReturn(false);

        // When
        RepairOrder assignedOrder = repairOrderService.assignMechanic("order-1", 7L);

        // Then
        assertSame(mechanic, assignedOrder.getMechanic());
        verify(mechanicService).getById(7L);
        verify(orderRepository).existsByMechanic_IdAndStatusAndIdNot(7L, StatusOrder.IN_PROGRESS, "order-1");
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void assignMechanic_shouldNotSaveWhenMechanicIsBusy() {
        // Given
        RepairOrder order = createdOrder();
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        EntityTestUtils.setField(mechanic, "id", 7L);
        stubOrder(order);
        when(mechanicService.getById(7L)).thenReturn(mechanic);
        when(orderRepository.existsByMechanic_IdAndStatusAndIdNot(7L, StatusOrder.IN_PROGRESS, "order-1"))
                .thenReturn(true);

        // When
        BusinessRuleViolationException exception = assertThrows(BusinessRuleViolationException.class,
                () -> repairOrderService.assignMechanic("order-1", 7L));

        // Then
        assertEquals("A mechanic cannot work on two active orders at the same time.", exception.getMessage());
        verify(mechanicService).getById(7L);
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void assignMechanic_shouldSkipMechanicLookupAndBusyCheckWhenUnassigning() {
        // Given
        RepairOrder order = createdOrder();
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        order.assignMechanic(mechanic);
        stubOrder(order);

        // When
        RepairOrder unassignedOrder = repairOrderService.assignMechanic("order-1", null);

        // Then
        assertNull(unassignedOrder.getMechanic());
        verifyNoInteractions(mechanicService);
        verify(orderRepository, never()).existsByMechanic_IdAndStatusAndIdNot(
                any(), any(), any());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void startOrder_shouldNotSaveWhenMechanicIsBusy() {
        // Given
        RepairOrder order = approvedOrder();
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        EntityTestUtils.setField(mechanic, "id", 7L);
        order.assignMechanic(mechanic);
        stubOrder(order);
        when(orderRepository.existsByMechanic_IdAndStatusAndIdNot(7L, StatusOrder.IN_PROGRESS, "order-1"))
                .thenReturn(true);

        // When
        BusinessRuleViolationException exception = assertThrows(BusinessRuleViolationException.class,
                () -> repairOrderService.startOrder("order-1"));

        // Then
        assertEquals("A mechanic cannot work on two active orders at the same time.", exception.getMessage());
        verify(orderRepository, never()).save(any(RepairOrder.class));
    }

    @Test
    void startOrder_shouldSaveWhenMechanicIsFree() {
        // Given
        RepairOrder order = approvedOrder();
        Mechanic mechanic = new Mechanic("Jordan Lee", "Motor");
        EntityTestUtils.setField(mechanic, "id", 7L);
        order.assignMechanic(mechanic);
        stubOrder(order);
        when(orderRepository.existsByMechanic_IdAndStatusAndIdNot(7L, StatusOrder.IN_PROGRESS, "order-1"))
                .thenReturn(false);

        // When
        RepairOrder startedOrder = repairOrderService.startOrder("order-1");

        // Then
        assertEquals(StatusOrder.IN_PROGRESS, startedOrder.getStatus());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void completeOrder_shouldPriceBaseCostAndSaveCompletedOrder() {
        // Given
        RepairOrder order = inProgressOrder(true);
        BigDecimal baseCost = new BigDecimal("35.00");
        BigDecimal commercialPrice = new BigDecimal("50.00");
        stubOrder(order);
        when(priceCalculator.calculateCommercialPrice(baseCost)).thenReturn(commercialPrice);

        // When
        RepairOrder completedOrder = repairOrderService.completeOrder("order-1");

        // Then
        assertEquals(StatusOrder.COMPLETED, completedOrder.getStatus());
        assertEquals(commercialPrice, completedOrder.getCommercialPrice());
        assertNotNull(completedOrder.getCompletedAt());
        verify(priceCalculator).calculateCommercialPrice(baseCost);
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void calculateCommercialOrderCost_shouldReturnCalculatorValue() {
        // Given
        RepairOrder order = orderWithTasks();
        BigDecimal baseCost = new BigDecimal("35.00");
        BigDecimal commercialPrice = new BigDecimal("50.00");
        stubOrder(order);
        when(priceCalculator.calculateCommercialPrice(baseCost)).thenReturn(commercialPrice);

        // When
        BigDecimal calculatedPrice = repairOrderService.calculateCommercialOrderCost("order-1");

        // Then
        assertEquals(commercialPrice, calculatedPrice);
        verify(priceCalculator).calculateCommercialPrice(baseCost);
    }

    @Test
    void transactionalAnnotations_shouldMatchReadAndWriteOperations() throws Exception {
        // Given / When / Then
        assertTransactional(ClientService.class, "registerClient", false, Client.class);
        assertTransactional(ClientService.class, "findById", true, Long.class);
        assertTransactional(ClientService.class, "getById", true, Long.class);
        assertTransactional(ClientService.class, "findByPhone", true, String.class);

        assertTransactional(MechanicService.class, "registerMechanic", false, Mechanic.class);
        assertTransactional(MechanicService.class, "findById", true, Long.class);
        assertTransactional(MechanicService.class, "getById", true, Long.class);
        assertTransactional(MechanicService.class, "findByNameAndSpecialization",
                true, String.class, String.class);

        assertTransactional(CarService.class, "registerCar", false, Car.class);
        assertTransactional(CarService.class, "findByVin", true, String.class);
        assertTransactional(CarService.class, "getByVin", true, String.class);

        assertTransactional(RepairOrderService.class, "createOrder", false, String.class, Long.class);
        assertTransactional(RepairOrderService.class, "getOrder", true, String.class);
        assertTransactional(RepairOrderService.class, "getAllOrders", true);
        assertTransactional(RepairOrderService.class, "getTaskCount", true, String.class);
        assertTransactional(RepairOrderService.class, "calculateCommercialOrderCost", true, String.class);
        assertTransactional(RepairOrderService.class, "addTasksToOrder", false, String.class, List.class);
        assertTransactional(RepairOrderService.class, "diagnoseOrder", false, String.class);
        assertTransactional(RepairOrderService.class, "approveOrder", false, String.class);
        assertTransactional(RepairOrderService.class, "assignMechanic", false, String.class, Long.class);
        assertTransactional(RepairOrderService.class, "startOrder", false, String.class);
        assertTransactional(RepairOrderService.class, "completeTask", false, String.class, Long.class);
        assertTransactional(RepairOrderService.class, "cancelOrder", false, String.class);
        assertTransactional(RepairOrderService.class, "completeOrder", false, String.class);
        assertTransactional(RepairOrderService.class, "getOrders", true, StatusOrder.class);
    }

    @Test
    void repairOrderService_shouldNotDeclareUpdateOrder() {
        // Given
        String methodName = "update" + "Order";

        // When
        Method[] methods = RepairOrderService.class.getDeclaredMethods();

        // Then
        assertFalse(List.of(methods).stream().anyMatch(method -> method.getName().equals(methodName)));
    }

    private void assertTransactional(
            Class<?> serviceClass,
            String methodName,
            boolean readOnly,
            Class<?>... parameterTypes
    ) throws Exception {
        Transactional transactional = serviceClass.getMethod(methodName, parameterTypes)
                .getAnnotation(Transactional.class);
        assertNotNull(transactional, methodName);
        assertEquals(readOnly, transactional.readOnly(), methodName);
    }
}
