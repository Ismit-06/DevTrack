package com.devtrack.dto;

import com.devtrack.enums.TaskPriority;
import com.devtrack.enums.TaskStatus;
import com.devtrack.model.Subtask;
import com.devtrack.model.Task;

import java.time.LocalDate;
import java.util.List;

public class TaskResponse {

    private String id;
    private String title;
    private String description;
    private boolean completed;
    private TaskPriority priority;
    private TaskStatus status;
    private LocalDate dueDate;
    private List<String> labels;
    private String projectId;
    private String assigneeUsername;
    private Double estimatedHours;
    private Double actualHours;
    private List<Subtask> subtasks;

    public TaskResponse() {
    }

    public TaskResponse(
            String id,
            String title,
            String description,
            boolean completed,
            TaskPriority priority,
            TaskStatus status,
            LocalDate dueDate,
            List<String> labels,
            String projectId,
            String assigneeUsername,
            Double estimatedHours,
            Double actualHours,
            List<Subtask> subtasks) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.completed = completed;
        this.priority = priority;
        this.status = status;
        this.dueDate = dueDate;
        this.labels = labels;
        this.projectId = projectId;
        this.assigneeUsername = assigneeUsername;
        this.estimatedHours = estimatedHours;
        this.actualHours = actualHours;
        this.subtasks = subtasks;
    }

    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.isCompleted(),
                task.getPriority(),
                task.getStatus(),
                task.getDueDate(),
                task.getLabels(),
                task.getProjectId(),
                task.getAssigneeUsername(),
                task.getEstimatedHours(),
                task.getActualHours(),
                task.getSubtasks()
        );
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isCompleted() {
        return completed;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public List<String> getLabels() {
        return labels;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getAssigneeUsername() {
        return assigneeUsername;
    }

    public Double getEstimatedHours() {
        return estimatedHours;
    }

    public Double getActualHours() {
        return actualHours;
    }

    public List<Subtask> getSubtasks() {
        return subtasks;
    }
}
