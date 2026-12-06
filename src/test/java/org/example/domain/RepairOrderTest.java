package org.example.domain;

import org.example.testutil.EntityTestUtils;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairOrderTest {
    private RepairOrder newOrder() {
        Client client = new Client("Alex", "555-0100");
        Car car = new Car("VIN123", "Toyota", "Camry", 2020, client);
        return new RepairOrder(car, client);
    }

    private Task newTask() {
        return new Task("Oil change", new BigDecimal("25.00"), new BigDecimal("10.00"), 30);
    }

    private RepairOrder orderAtStatus(StatusOrder status) {
        RepairOrder order = newOrder();
        if (status == StatusOrder.DIAGNOSED) {
            order.diagnose();
        } else if (status == StatusOrder.APPROVED) {
            order.addTasks(List.of(newTask()));
            order.diagnose();
            order.approve();
        } else if (status == StatusOrder.IN_PROGRESS || status == StatusOrder.COMPLETED) {
            Task task = newTask();
            order.addTasks(List.of(task));
            order.diagnose();
            order.approve();
            order.assignMechanic(new Mechanic("Jordan", "Motor"));
            order.start();
            if (status == StatusOrder.COMPLETED) {
                task.markCompleted();
                order.complete(new BigDecimal("50.00"));
            }
        } else if (status == StatusOrder.CANCELLED) {
            order.cancel();
        }
        return order;
    }

    private void assertIllegalState(String message, org.junit.jupiter.api.function.Executable action) {
        IllegalStateException exception = assertThrows(IllegalStateException.class, action);
        assertEquals(message, exception.getMessage());
    }

    @Nested
    class Construction {
        @Test
        void constructor_shouldCreateAndRegisterCreatedOrder() {
            // Given
            Client client = new Client("Alex", "555-0100");
            Car car = new Car("VIN123", "Toyota", "Camry", 2020, client);

            // When
            RepairOrder order = new RepairOrder(car, client);

            // Then
            assertEquals(StatusOrder.CREATED, order.getStatus());
            assertTrue(car.getRepairOrders().contains(order));
            assertTrue(client.getRepairOrders().contains(order));
        }

        @Test
        void constructor_shouldRejectNullCar() {
            // Given
            Client client = new Client("Alex", "555-0100");

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> new RepairOrder(null, client));

            // Then
            assertEquals("Car cannot be null.", exception.getMessage());
        }

        @Test
        void constructor_shouldRejectNullClient() {
            // Given
            Car car = new Car("VIN123", "Toyota", "Camry", 2020, new Client("Alex", "555-0100"));

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> new RepairOrder(car, null));

            // Then
            assertEquals("Client cannot be null.", exception.getMessage());
        }
    }

    @Nested
    class AddTasks {
        @Test
        void addTasks_shouldAttachAndAddTasks() {
            // Given
            RepairOrder order = newOrder();
            Task task = newTask();

            // When
            order.addTasks(List.of(task));

            // Then
            assertEquals(List.of(task), order.getTasks());
            assertEquals(order, task.getRepairOrder());
        }

        @Test
        void addTasks_shouldRejectNullList() {
            // Given
            RepairOrder order = newOrder();

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> order.addTasks(null));

            // Then
            assertEquals("Task list cannot be null.", exception.getMessage());
        }

        @Test
        void addTasks_shouldRejectNullElement() {
            // Given
            RepairOrder order = newOrder();
            List<Task> tasks = new ArrayList<>();
            tasks.add(null);

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> order.addTasks(tasks));

            // Then
            assertEquals("Cannot add a null task.", exception.getMessage());
        }

        @Test
        void addTasks_shouldRejectDuplicateTaskInBatch() {
            // Given
            RepairOrder order = newOrder();
            Task task = newTask();

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> order.addTasks(List.of(task, task)));

            // Then
            assertEquals("A task cannot appear more than once in a batch.", exception.getMessage());
        }

        @Test
        void addTasks_shouldNotAttachAnyTaskWhenBatchIsInvalid() {
            // Given
            RepairOrder order = newOrder();
            Task validTask = newTask();
            Task persistedTask = newTask();
            EntityTestUtils.setField(persistedTask, "id", 1L);

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> order.addTasks(List.of(validTask, persistedTask)));

            // Then
            assertEquals("Only new tasks can be added to an order.", exception.getMessage());
            assertTrue(order.getTasks().isEmpty());
            assertNull(validTask.getRepairOrder());
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, names = {"COMPLETED", "CANCELLED"})
        void addTasks_shouldRejectCompletedOrCancelledOrder(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Cannot modify a completed or cancelled order.",
                    () -> order.addTasks(List.of(newTask())));
        }
    }

    @Nested
    class DiagnoseAndApprove {
        @Test
        void diagnose_shouldMoveCreatedOrderToDiagnosed() {
            // Given
            RepairOrder order = newOrder();

            // When
            order.diagnose();

            // Then
            assertEquals(StatusOrder.DIAGNOSED, order.getStatus());
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, mode = EnumSource.Mode.EXCLUDE, names = "CREATED")
        void diagnose_shouldRejectWrongStatus(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Invalid transition: Only created orders can be diagnosed.", order::diagnose);
        }

        @Test
        void approve_shouldMoveDiagnosedOrderWithTasksToApproved() {
            // Given
            RepairOrder order = newOrder();
            order.addTasks(List.of(newTask()));
            order.diagnose();

            // When
            order.approve();

            // Then
            assertEquals(StatusOrder.APPROVED, order.getStatus());
        }

        @Test
        void approve_shouldRejectOrderWithoutTasks() {
            // Given
            RepairOrder order = newOrder();
            order.diagnose();

            // When / Then
            assertIllegalState("An order must have at least one task before it can be approved", order::approve);
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, mode = EnumSource.Mode.EXCLUDE, names = "DIAGNOSED")
        void approve_shouldRejectWrongStatus(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Invalid transition: Only diagnosed orders can be approved.", order::approve);
        }
    }

    @Nested
    class AssignMechanic {
        @Test
        void assignMechanic_shouldSetAndRegisterMechanic() {
            // Given
            RepairOrder order = newOrder();
            Mechanic mechanic = new Mechanic("Jordan", "Motor");

            // When
            order.assignMechanic(mechanic);

            // Then
            assertEquals(mechanic, order.getMechanic());
            assertTrue(mechanic.getRepairOrders().contains(order));
        }

        @Test
        void assignMechanic_shouldReplaceAndUnregisterPreviousMechanic() {
            // Given
            RepairOrder order = newOrder();
            Mechanic first = new Mechanic("Jordan", "Motor");
            Mechanic replacement = new Mechanic("Taylor", "Diagnostics");
            order.assignMechanic(first);

            // When
            order.assignMechanic(replacement);

            // Then
            assertFalse(first.getRepairOrders().contains(order));
            assertTrue(replacement.getRepairOrders().contains(order));
            assertEquals(replacement, order.getMechanic());
        }

        @Test
        void assignMechanic_shouldClearMechanicAndBackReference() {
            // Given
            RepairOrder order = newOrder();
            Mechanic mechanic = new Mechanic("Jordan", "Motor");
            order.assignMechanic(mechanic);

            // When
            order.assignMechanic(null);

            // Then
            assertNull(order.getMechanic());
            assertFalse(mechanic.getRepairOrders().contains(order));
        }

        @Test
        void assignMechanic_shouldRejectClearingDuringProgress() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);

            // When / Then
            assertIllegalState("An active order must have an appointed mechanic",
                    () -> order.assignMechanic(null));
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, names = {"COMPLETED", "CANCELLED"})
        void assignMechanic_shouldRejectCompletedOrCancelledOrder(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Cannot modify a completed or cancelled order.",
                    () -> order.assignMechanic(new Mechanic("Jordan", "Motor")));
        }
    }

    @Nested
    class Start {
        @Test
        void start_shouldMoveApprovedOrderWithMechanicToInProgress() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.APPROVED);
            order.assignMechanic(new Mechanic("Jordan", "Motor"));

            // When
            order.start();

            // Then
            assertEquals(StatusOrder.IN_PROGRESS, order.getStatus());
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, mode = EnumSource.Mode.EXCLUDE, names = "APPROVED")
        void start_shouldRejectWrongStatus(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("An order must be approved before it can start", order::start);
        }

        @Test
        void start_shouldRejectMissingMechanic() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.APPROVED);

            // When / Then
            assertIllegalState("A mechanic must be appointed before an order can start", order::start);
        }
    }

    @Nested
    class CompleteTask {
        @Test
        void completeTask_shouldMarkAndReturnMatchingTask() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);
            Task task = order.getTasks().get(0);
            EntityTestUtils.setField(task, "id", 7L);

            // When
            Task completedTask = order.completeTask(7L);

            // Then
            assertEquals(task, completedTask);
            assertTrue(task.isCompleted());
        }

        @Test
        void completeTask_shouldRejectUnknownTaskId() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);
            Task task = order.getTasks().get(0);
            EntityTestUtils.setField(task, "id", 7L);

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> order.completeTask(8L));

            // Then
            assertEquals("Task is not found in order: 8", exception.getMessage());
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, mode = EnumSource.Mode.EXCLUDE, names = "IN_PROGRESS")
        void completeTask_shouldRejectWrongStatus(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Only in-progress orders can have tasks completed.",
                    () -> order.completeTask(1L));
        }
    }

    @Nested
    class CalculateBaseCost {
        @Test
        void calculateBaseCost_shouldSumTaskCosts() {
            // Given
            RepairOrder order = newOrder();
            order.addTasks(List.of(
                    new Task("Oil change", new BigDecimal("25.50"), new BigDecimal("10.00"), 30),
                    new Task("Filter", new BigDecimal("15.25"), new BigDecimal("5.50"), 15)));

            // When
            BigDecimal baseCost = order.calculateBaseCost();

            // Then
            assertEquals(new BigDecimal("56.25"), baseCost);
        }
    }

    @Nested
    class Complete {
        @Test
        void complete_shouldSetPriceTimestampAndCompletedStatus() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);
            order.getTasks().get(0).markCompleted();
            BigDecimal commercialPrice = new BigDecimal("50.00");

            // When
            order.complete(commercialPrice);

            // Then
            assertEquals(StatusOrder.COMPLETED, order.getStatus());
            assertEquals(commercialPrice, order.getCommercialPrice());
            assertNotNull(order.getCompletedAt());
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, mode = EnumSource.Mode.EXCLUDE, names = "IN_PROGRESS")
        void complete_shouldRejectWrongStatus(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Only in-progress orders can be completed.",
                    () -> order.complete(BigDecimal.ZERO));
        }

        @Test
        void complete_shouldRejectOrderWithoutTasks() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);
            EntityTestUtils.setField(order, "tasks", new ArrayList<>());

            // When / Then
            assertIllegalState("All tasks must be completed before the order can be completed",
                    () -> order.complete(BigDecimal.ZERO));
        }

        @Test
        void complete_shouldRejectIncompleteTask() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);

            // When / Then
            assertIllegalState("All tasks must be completed before the order can be completed",
                    () -> order.complete(BigDecimal.ZERO));
        }

        @ParameterizedTest
        @NullSource
        @CsvSource({"-0.01"})
        void complete_shouldRejectNullOrNegativePrice(BigDecimal price) {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);
            order.getTasks().forEach(Task::markCompleted);

            // When
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> order.complete(price));

            // Then
            assertEquals("Commercial price cannot be null or negative.", exception.getMessage());
        }
    }

    @Nested
    class Cancel {
        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, names = {"CREATED", "DIAGNOSED", "APPROVED"})
        void cancel_shouldCancelNonActiveOrder(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When
            order.cancel();

            // Then
            assertEquals(StatusOrder.CANCELLED, order.getStatus());
        }

        @Test
        void cancel_shouldRejectInProgressOrder() {
            // Given
            RepairOrder order = orderAtStatus(StatusOrder.IN_PROGRESS);

            // When / Then
            assertIllegalState("Cannot cancel an order that is already in progress.", order::cancel);
        }

        @ParameterizedTest
        @EnumSource(value = StatusOrder.class, names = {"COMPLETED", "CANCELLED"})
        void cancel_shouldRejectCompletedOrCancelledOrder(StatusOrder status) {
            // Given
            RepairOrder order = orderAtStatus(status);

            // When / Then
            assertIllegalState("Cannot cancel an already completed or cancelled order.", order::cancel);
        }
    }
}
