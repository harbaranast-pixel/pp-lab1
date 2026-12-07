package org.example.service;

import org.example.domain.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class AutoRepairService {
    private ClientService clientService;
    private CarService carService;
    private MechanicService mechanicService;
    private RepairOrderService repairOrderService;

    public AutoRepairService(
            ClientService clientService,
            CarService carService,
            MechanicService mechanicService,
            RepairOrderService repairOrderService
    ) {
        this.clientService = clientService;
        this.carService = carService;
        this.mechanicService = mechanicService;
        this.repairOrderService = repairOrderService;
    }

    public Client registerClient(Client client) {
        return clientService.registerClient(client);
    }

    public Optional<Client> findClientById(Long id) {
        return clientService.findById(id);
    }

    public Client getClientById(Long id) {
        return clientService.getById(id);
    }

    public Optional<Client> findClientByPhone(String phone) {
        return clientService.findByPhone(phone);
    }

    public Car registerCar(Car car) {
        return carService.registerCar(car);
    }

    public Optional<Car> findCarByVin(String vinCode) {
        return carService.findByVin(vinCode);
    }

    public Car getCarByVin(String vinCode) {
        return carService.getByVin(vinCode);
    }

    public Mechanic registerMechanic(Mechanic mechanic) {
        return mechanicService.registerMechanic(mechanic);
    }

    public Optional<Mechanic> findMechanicById(Long id) {
        return mechanicService.findById(id);
    }

    public Mechanic getMechanicById(Long id) {
        return mechanicService.getById(id);
    }

    public Optional<Mechanic> findMechanicByNameAndSpecialization(String name, String specialization) {
        return mechanicService.findByNameAndSpecialization(name, specialization);
    }

    public RepairOrder createOrder(String carVin, Long clientId) {
        return repairOrderService.createOrder(carVin, clientId);
    }

    public RepairOrder getOrder(String id) {
        return repairOrderService.getOrder(id);
    }

    public List<RepairOrder> getAllOrders() {
        return repairOrderService.getAllOrders();
    }

    public long getTaskCount(String orderId) {
        return repairOrderService.getTaskCount(orderId);
    }

    public BigDecimal calculateCommercialOrderCost(String orderId) {
        return repairOrderService.calculateCommercialOrderCost(orderId);
    }

    public RepairOrder addTasksToOrder(String orderId, List<Task> tasks) {
        return repairOrderService.addTasksToOrder(orderId, tasks);
    }

    public RepairOrder diagnoseOrder(String orderId) {
        return repairOrderService.diagnoseOrder(orderId);
    }

    public RepairOrder approveOrder(String orderId) {
        return repairOrderService.approveOrder(orderId);
    }

    public RepairOrder assignMechanic(String orderId, Long mechanicId) {
        return repairOrderService.assignMechanic(orderId, mechanicId);
    }

    public RepairOrder startOrder(String orderId) {
        return repairOrderService.startOrder(orderId);
    }

    public Task completeTask(String orderId, Long taskId) {
        return repairOrderService.completeTask(orderId, taskId);
    }

    public RepairOrder cancelOrder(String orderId) {
        return repairOrderService.cancelOrder(orderId);
    }

    public RepairOrder completeOrder(String orderId) {
        return repairOrderService.completeOrder(orderId);
    }

    public Car registerCar(String vinCode, String brand, String model, int year, Long ownerId) {
        return carService.registerCar(vinCode, brand, model, year, ownerId);
    }

    public List<RepairOrder> getOrders(StatusOrder status) {
        return repairOrderService.getOrders(status);
    }
}
