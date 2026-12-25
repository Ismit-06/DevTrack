package com.devtrack.service;

import com.devtrack.dto.TaskResponse;
import com.devtrack.enums.TaskPriority;
import com.devtrack.enums.TaskStatus;
import com.devtrack.exception.TaskNotFoundException;
import com.devtrack.model.Project;
import com.devtrack.model.Task;
import com.devtrack.repository.TaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectService projectService;
    private final NotificationService notificationService;

    public TaskService(
            TaskRepository taskRepository,
            ProjectService projectService,
            NotificationService notificationService) {
        this.taskRepository = taskRepository;
        this.projectService = projectService;
        this.notificationService = notificationService;
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }

    private boolean canAccessTask(Task task) {
        String user = currentUsername();
        if (user == null) {
            return true;
        }
        if (user.equals(task.getUsername()) || user.equals(task.getAssigneeUsername())) {
            return true;
        }
        if (task.getProjectId() != null) {
            try {
                projectService.getProjectById(task.getProjectId());
                return true;
            } catch (Exception ignored) {
                return false;
            }
        }
        return false;
    }

    public List<Task> getAllTasks() {
        return taskRepository.findByUsername(currentUsername());
    }

    public Task createTask(Task task) {
        if (task.getProjectId() != null && !task.getProjectId().isBlank()) {
            projectService.getProjectById(task.getProjectId());
        }
        task.setUsername(currentUsername());
        if (task.getStatus() == TaskStatus.DONE) {
            task.setCompleted(true);
        }
        Task saved = taskRepository.save(task);
        if (saved.getAssigneeUsername() != null && !saved.getAssigneeUsername().isBlank()) {
            notificationService.notify(saved.getAssigneeUsername(), "You were assigned task: " + saved.getTitle());
        }
        return saved;
    }

    public Task getTaskById(String id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        if (!canAccessTask(task)) {
            throw new TaskNotFoundException(id);
        }
        return task;
    }

    public void deleteTask(String id) {
        Task task = getTaskById(id);
        taskRepository.deleteById(task.getId());
    }

    public Task updateTask(String id, Task updateTask) {
        Task existingTask = getTaskById(id);
        if (updateTask.getProjectId() != null && !updateTask.getProjectId().isBlank()) {
            projectService.getProjectById(updateTask.getProjectId());
        }
        existingTask.setTitle(updateTask.getTitle());
        existingTask.setDescription(updateTask.getDescription());
        existingTask.setCompleted(updateTask.isCompleted());
        existingTask.setPriority(updateTask.getPriority());
        existingTask.setStatus(updateTask.getStatus());
        existingTask.setDueDate(updateTask.getDueDate());
        existingTask.setLabels(updateTask.getLabels());
        existingTask.setProjectId(updateTask.getProjectId());
        existingTask.setAssigneeUsername(updateTask.getAssigneeUsername());
        existingTask.setEstimatedHours(updateTask.getEstimatedHours());
        existingTask.setActualHours(updateTask.getActualHours());
        existingTask.setSubtasks(updateTask.getSubtasks());
        return taskRepository.save(existingTask);
    }

    public Task toggleTaskCompletion(String id) {
        Task task = getTaskById(id);
        boolean nextCompleted = !task.isCompleted();
        task.setCompleted(nextCompleted);
        task.setStatus(nextCompleted ? TaskStatus.DONE : TaskStatus.TO_DO);
        return taskRepository.save(task);
    }

    public Task updateTaskStatus(String id, TaskStatus status) {
        Task task = getTaskById(id);
        task.setStatus(status);
        task.setCompleted(status == TaskStatus.DONE);
        return taskRepository.save(task);
    }

    public List<Task> getProjectTasks(String projectId) {
        Project project = projectService.getProjectById(projectId);
        return taskRepository.findByProjectId(project.getId());
    }

    public Map<TaskStatus, List<TaskResponse>> getProjectBoard(String projectId) {
        List<Task> tasks = getProjectTasks(projectId);
        Map<TaskStatus, List<TaskResponse>> board = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            board.put(status, tasks.stream()
                    .filter(t -> (t.getStatus() != null ? t.getStatus() : TaskStatus.TO_DO) == status)
                    .map(TaskResponse::from)
                    .toList());
        }
        return board;
    }

    public List<Task> getTasksAssignedToMe() {
        return taskRepository.findByAssigneeUsername(currentUsername());
    }

    public Page<Task> getTasksByCompletionStatus(boolean completed, Pageable pageable) {
        return taskRepository.findByUsernameAndCompleted(currentUsername(), completed, pageable);
    }

    public List<Task> getTasksByCompletionStatus(boolean completed) {
        return taskRepository.findByUsernameAndCompleted(currentUsername(), completed);
    }

    public Page<Task> getAllTasks(Pageable pageable) {
        return taskRepository.findByUsername(currentUsername(), pageable);
    }

    public List<Task> searchTasks(String keyword) {
        String user = currentUsername();
        return taskRepository.findByUsernameAndTitleContainingIgnoreCaseOrUsernameAndDescriptionContainingIgnoreCase(
                user, keyword, user, keyword);
    }

    public Page<Task> searchTasks(String keyword, Pageable pageable) {
        String user = currentUsername();
        return taskRepository.findByUsernameAndTitleContainingIgnoreCaseOrUsernameAndDescriptionContainingIgnoreCase(
                user, keyword, user, keyword, pageable);
    }

    public List<Task> getTasksByStatus(TaskStatus status) {
        return taskRepository.findByUsernameAndStatus(currentUsername(), status);
    }

    public List<Task> getTasksByPriority(TaskPriority priority) {
        return taskRepository.findByUsernameAndPriority(currentUsername(), priority);
    }
}
