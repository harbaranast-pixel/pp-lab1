package org.example.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.example.exception.BusinessRuleViolationException;
import org.example.exception.ResourceNotFoundException;

@Entity
@Table(name = "repair_orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_vin", nullable = false)
    private Car car;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private Mechanic mechanic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusOrder status;

    @Column(name = "commercial_price", precision = 10, scale = 2)
    private BigDecimal commercialPrice;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "repairOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<Task> tasks = new ArrayList<>();

    public RepairOrder(Car car, Client client) {
        if (car == null) {
            throw new IllegalArgumentException("Car cannot be null.");
        }
        if (client == null) {
            throw new IllegalArgumentException("Client cannot be null.");
        }

        if (!car.getOwner().equals(client)) {
            throw new BusinessRuleViolationException("Car does not belong to the specified client.");
        }
        this.car = car;
        this.client = client;
        this.status = StatusOrder.CREATED;
        car.addRepairOrder(this);
        client.addRepairOrder(this);
    }

    public List<Task> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    public void addTasks(List<Task> taskBatch) {
        requireModifiable();
        if (taskBatch == null) {
            throw new IllegalArgumentException("Task list cannot be null.");
        }
        if (taskBatch.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Cannot add a null task.");
        }
        if (taskBatch.stream().distinct().count() != taskBatch.size()) {
            throw new IllegalArgumentException("A task cannot appear more than once in a batch.");
        }
        if (taskBatch.stream().anyMatch(task -> task.getId() != null || task.getRepairOrder() != null)) {
            throw new IllegalArgumentException("Only new tasks can be added to an order.");
        }

        taskBatch.forEach(task -> task.attachToOrder(this));
        taskBatch.forEach(this.tasks::add);
    }

    public void diagnose() {
        requireStatus(StatusOrder.CREATED,
                "Invalid transition: Only created orders can be diagnosed.");
        this.status = StatusOrder.DIAGNOSED;
    }

    public void approve() {
        requireStatus(StatusOrder.DIAGNOSED,
                "Invalid transition: Only diagnosed orders can be approved.");
        if (tasks.isEmpty()) {
            throw new  BusinessRuleViolationException("An order must have at least one task before it can be approved");
        }
        this.status = StatusOrder.APPROVED;
    }

    public void assignMechanic(Mechanic mechanic) {
        requireModifiable();
        if (mechanic == null) {
            if (status == StatusOrder.IN_PROGRESS) {
                throw new BusinessRuleViolationException("An active order must have an appointed mechanic");
            }
            if (this.mechanic != null) {
                this.mechanic.removeRepairOrder(this);
            }
            this.mechanic = null;
            return;
        }

        if (this.mechanic != null && this.mechanic != mechanic) {
            this.mechanic.removeRepairOrder(this);
        }
        this.mechanic = mechanic;
        mechanic.addRepairOrder(this);
    }

    public void start() {
        if (status != StatusOrder.APPROVED) {
            throw new BusinessRuleViolationException("An order must be approved before it can start");
        }
        if (mechanic == null) {
            throw new BusinessRuleViolationException("A mechanic must be appointed before an order can start");
        }
        this.status = StatusOrder.IN_PROGRESS;
    }

    public Task completeTask(Long taskId) {
        requireStatus(StatusOrder.IN_PROGRESS,
                "Only in-progress orders can have tasks completed.");
        Task task = tasks.stream()
                .filter(candidate -> candidate.getId() != null && candidate.getId().equals(taskId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Task is not found in order: " + taskId));
        task.markCompleted();
        return task;
    }

    public BigDecimal calculateBaseCost() {
        return tasks.stream()
                .map(Task::getTotalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void complete(BigDecimal commercialPrice) {
        requireStatus(StatusOrder.IN_PROGRESS,
                "Only in-progress orders can be completed.");
        if (tasks.isEmpty() || tasks.stream().anyMatch(task -> !task.isCompleted())) {
            throw new BusinessRuleViolationException("All tasks must be completed before the order can be completed");
        }
        if (commercialPrice == null || commercialPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Commercial price cannot be null or negative.");
        }
        this.commercialPrice = commercialPrice;
        this.completedAt = LocalDateTime.now();
        this.status = StatusOrder.COMPLETED;
    }

    public void cancel() {
        if (status == StatusOrder.COMPLETED || status == StatusOrder.CANCELLED) {
            throw new BusinessRuleViolationException("Cannot cancel an already completed or cancelled order.");
        }
        if (status == StatusOrder.IN_PROGRESS) {
            throw new BusinessRuleViolationException("Cannot cancel an order that is already in progress.");
        }
        this.status = StatusOrder.CANCELLED;
    }

    private void requireModifiable() {
        if (status == StatusOrder.COMPLETED || status == StatusOrder.CANCELLED) {
            throw new BusinessRuleViolationException("Cannot modify a completed or cancelled order.");
        }
    }

    private void requireStatus(StatusOrder expected, String message) {
        if (status != expected) {
            throw new BusinessRuleViolationException(message);
        }
    }
}
