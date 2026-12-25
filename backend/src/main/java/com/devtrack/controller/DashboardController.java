package com.devtrack.controller;

import com.devtrack.enums.TaskStatus;
import com.devtrack.model.Project;
import com.devtrack.model.Task;
import com.devtrack.service.ProjectService;
import com.devtrack.service.TaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final TaskService taskService;
    private final ProjectService projectService;

    public DashboardController(TaskService taskService, ProjectService projectService) {
        this.taskService = taskService;
        this.projectService = projectService;
    }

    @GetMapping
    public Map<String, Object> getDashboardStats() {
        List<Task> tasks = taskService.getAllTasks();
        List<Task> assigned = taskService.getTasksAssignedToMe();
        List<Project> projects = projectService.getMyProjects();
        LocalDate today = LocalDate.now();

        long completed = tasks.stream().filter(Task::isCompleted).count();
        long todo = tasks.stream().filter(t -> t.getStatus() == TaskStatus.TO_DO).count();
        long inProgress = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        long inReview = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_REVIEW).count();
        long overdue = tasks.stream()
                .filter(t -> !t.isCompleted() && t.getDueDate() != null && t.getDueDate().isBefore(today))
                .count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalTasks", tasks.size());
        stats.put("completedTasks", completed);
        stats.put("todoTasks", todo);
        stats.put("inProgressTasks", inProgress);
        stats.put("inReviewTasks", inReview);
        stats.put("overdueTasks", overdue);
        stats.put("assignedToMe", assigned.size());
        stats.put("totalProjects", projects.size());
        return stats;
    }
}
