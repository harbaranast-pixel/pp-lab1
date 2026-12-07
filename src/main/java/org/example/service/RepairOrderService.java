package org.example.service;

import org.example.domain.StatusOrder;
import org.example.exception.BusinessRuleViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.domain.Car;
import org.example.domain.Client;
import org.example.domain.Mechanic;
import org.example.domain.RepairOrder;
import org.example.domain.Task;
import org.example.pricing.PriceCalculator;
import org.example.repository.RepairOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class RepairOrderService {
    private RepairOrderRepository orderRepository;
    private CarService carService;
    private ClientService clientService;
    private MechanicService mechanicService;
    private PriceCalculator priceCalculator;

    public RepairOrderService(
            RepairOrderRepository orderRepository,
            CarService carService,
            ClientService clientService,
            MechanicService mechanicService,
            PriceCalculator priceCalculator
    ) {
        this.orderRepository = orderRepository;
        this.carService = carService;
        this.clientService = clientService;
        this.mechanicService = mechanicService;
        this.priceCalculator = priceCalculator;
    }

    @Transactional
    public RepairOrder createOrder(String carVin, Long clientId) {
        if (carVin == null) {
            throw new IllegalArgumentException("Cannot create order: Car is not registered in this service.");
        }
        Car car = carService.findByVin(carVin)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cannot create order: Car is not registered in this service."));
        if (clientId == null) {
            throw new IllegalArgumentException("Cannot create order: Client is not registered in this service.");
        }
        Client client = clientService.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cannot create order: Client is not registered in this service."));

        return orderRepository.save(new RepairOrder(car, client));
    }

    @Transactional(readOnly = true)
    public RepairOrder getOrder(String id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order is not found:" + id));
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> getAllOrders() {
        return orderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public long getTaskCount(String orderId) {
        return getOrder(orderId).getTasks().size();
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateCommercialOrderCost(String orderId) {
        return priceCalculator.calculateCommercialPrice(getOrder(orderId).calculateBaseCost());
    }

    @Transactional
    public RepairOrder addTasksToOrder(String orderId, List<Task> tasks) {
        RepairOrder order = getOrder(orderId);
        order.addTasks(tasks);
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder diagnoseOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.diagnose();
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder approveOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.approve();
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder assignMechanic(String orderId, Long mechanicId) {
        RepairOrder order = getOrder(orderId);
        Mechanic mechanic = mechanicId == null ? null : mechanicService.getById(mechanicId);
        order.assignMechanic(mechanic);
        if (mechanic != null && orderRepository.existsByMechanic_IdAndStatusAndIdNot(
                mechanicId, StatusOrder.IN_PROGRESS, orderId)) {
            throw new BusinessRuleViolationException("A mechanic cannot work on two active orders at the same time.");
        }
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder startOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        if (order.getStatus() == StatusOrder.APPROVED
                && order.getMechanic() != null
                && orderRepository.existsByMechanic_IdAndStatusAndIdNot(
                order.getMechanic().getId(), StatusOrder.IN_PROGRESS, orderId)) {
            throw new BusinessRuleViolationException("A mechanic cannot work on two active orders at the same time.");
        }
        order.start();
        return orderRepository.save(order);
    }

    @Transactional
    public Task completeTask(String orderId, Long taskId) {
        RepairOrder order = getOrder(orderId);
        Task task = order.completeTask(taskId);
        orderRepository.save(order);
        return task;
    }

    @Transactional
    public RepairOrder cancelOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        order.cancel();
        return orderRepository.save(order);
    }

    @Transactional
    public RepairOrder completeOrder(String orderId) {
        RepairOrder order = getOrder(orderId);
        BigDecimal commercialPrice = priceCalculator.calculateCommercialPrice(order.calculateBaseCost());
        order.complete(commercialPrice);
        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> getOrders(StatusOrder status) {
        return status == null ? orderRepository.findAll() : orderRepository.findByStatus(status);
    }
}
