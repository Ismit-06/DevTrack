package com.devtrack.controller;

import com.devtrack.dto.TaskRequest;
import com.devtrack.dto.TaskResponse;
import com.devtrack.enums.TaskPriority;
import com.devtrack.enums.TaskStatus;
import com.devtrack.model.Task;
import com.devtrack.service.TaskService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {
    private final TaskService taskService;
    public TaskController(TaskService taskService){
        this.taskService=taskService;
    }

    @GetMapping
    public List<TaskResponse> getAllTasks(){
        return taskService.getAllTasks().stream()
                .map(TaskResponse::from)
                .toList();
    }

    @PostMapping
    @PreAuthorize("!hasRole('VIEWER')")
    public TaskResponse createTask(@Valid @RequestBody TaskRequest request){
        return TaskResponse.from(taskService.createTask(toTask(request)));
    }

    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable String id) {
        return TaskResponse.from(taskService.getTaskById(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("!hasRole('VIEWER')")
    public ResponseEntity<Void> deleteTask(@PathVariable String id){
        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    @PreAuthorize("!hasRole('VIEWER')")
    public TaskResponse updateTask(
            @PathVariable String id,
            @Valid @RequestBody TaskRequest request) {
        return TaskResponse.from(taskService.updateTask(id, toTask(request)));
    }

    private Task toTask(TaskRequest request) {
        Task task = new Task(null, request.getTitle(), request.getDescription(), request.isCompleted());
        task.setPriority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM);
        task.setStatus(request.getStatus() != null ? request.getStatus() : TaskStatus.TO_DO);
        task.setDueDate(request.getDueDate());
        task.setLabels(request.getLabels() != null ? request.getLabels() : List.of());
        task.setProjectId(request.getProjectId());
        task.setAssigneeUsername(request.getAssigneeUsername());
        task.setEstimatedHours(request.getEstimatedHours());
        task.setActualHours(request.getActualHours());
        task.setSubtasks(request.getSubtasks());
        return task;
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("!hasRole('VIEWER')")
    public TaskResponse toggleTaskCompletion(@PathVariable String id) {
        return TaskResponse.from(taskService.toggleTaskCompletion(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("!hasRole('VIEWER')")
    public TaskResponse updateTaskStatus(
            @PathVariable String id,
            @RequestParam TaskStatus status) {
        return TaskResponse.from(taskService.updateTaskStatus(id, status));
    }

    @GetMapping("/assigned")
    public List<TaskResponse> getTasksAssignedToMe() {
        return taskService.getTasksAssignedToMe().stream()
                .map(TaskResponse::from)
                .toList();
    }

    @GetMapping(params = "completed")
    public List<TaskResponse> getTasksByCompletionStatus(
            @RequestParam boolean completed){
        return taskService.getTasksByCompletionStatus(completed).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @GetMapping("/paginated")
    public Page<TaskResponse> getTasksPaginated(
            @RequestParam(required=false) Boolean completed,
            @PageableDefault(size = 10,sort = "id") Pageable pageable){

        Page<Task> tasks = (completed != null)
                ? taskService.getTasksByCompletionStatus(completed, pageable)
                : taskService.getAllTasks(pageable);

        return tasks.map(TaskResponse::from);
    }

    @GetMapping("/search")
    public List<TaskResponse> searchTasks(@RequestParam String keyword){
        return taskService.searchTasks(keyword).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @GetMapping("/search/paginated")
    public Page<TaskResponse> searchTasksPaginated(
            @RequestParam String keyword,
            @PageableDefault(size = 10, sort = "title") Pageable pageable) {
        return taskService.searchTasks(keyword, pageable).map(TaskResponse::from);
    }

    @GetMapping(params = "status")
    public List<TaskResponse> getTasksByStatus(@RequestParam TaskStatus status) {
        return taskService.getTasksByStatus(status).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @GetMapping(params = "priority")
    public List<TaskResponse> getTasksByPriority(@RequestParam TaskPriority priority) {
        return taskService.getTasksByPriority(priority).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @GetMapping("/export/csv")
    public ResponseEntity<String> exportTasksCsv() {
        List<Task> tasks = taskService.getAllTasks();
        StringBuilder sb = new StringBuilder("id,title,priority,status,completed,dueDate,assignee\n");
        for (Task t : tasks) {
            sb.append(csvEscape(t.getId())).append(',')
                    .append(csvEscape(t.getTitle())).append(',')
                    .append(t.getPriority()).append(',')
                    .append(t.getStatus()).append(',')
                    .append(t.isCompleted()).append(',')
                    .append(t.getDueDate() != null ? t.getDueDate() : "").append(',')
                    .append(csvEscape(t.getAssigneeUsername())).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=devtrack-tasks.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(sb.toString());
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

}
