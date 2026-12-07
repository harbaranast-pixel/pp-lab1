package org.example.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AddTasksRequest(
        @NotEmpty(message = "Task list cannot be empty.")
        List<@NotNull(message = "Cannot add a null task.") @Valid CreateTaskRequest> tasks
) {
}
