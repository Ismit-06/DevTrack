package com.devtrack.controller;

import com.devtrack.dto.TaskResponse;
import com.devtrack.enums.TaskStatus;
import com.devtrack.model.Project;
import com.devtrack.service.ProjectService;
import com.devtrack.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final TaskService taskService;

    public ProjectController(ProjectService projectService, TaskService taskService) {
        this.projectService = projectService;
        this.taskService = taskService;
    }

    @PostMapping
    @PreAuthorize("!hasRole('VIEWER')")
    public Project createProject(@Valid @RequestBody Project project) {
        return projectService.createProject(project);
    }

    @GetMapping
    public List<Project> getMyProjects() {
        return projectService.getMyProjects();
    }

    @GetMapping("/{id}")
    public Project getProjectById(@PathVariable String id) {
        return projectService.getProjectById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("!hasRole('VIEWER')")
    public Project updateProject(@PathVariable String id, @Valid @RequestBody Project project) {
        return projectService.updateProject(id, project);
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("!hasRole('VIEWER')")
    public Project addMember(@PathVariable String id, @RequestParam String username) {
        return projectService.addMember(id, username);
    }

    @DeleteMapping("/{id}/members")
    @PreAuthorize("!hasRole('VIEWER')")
    public Project removeMember(@PathVariable String id, @RequestParam String username) {
        return projectService.removeMember(id, username);
    }

    @GetMapping("/{id}/tasks")
    public List<TaskResponse> getProjectTasks(@PathVariable String id) {
        return taskService.getProjectTasks(id).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @GetMapping("/{id}/board")
    public Map<TaskStatus, List<TaskResponse>> getProjectBoard(@PathVariable String id) {
        return taskService.getProjectBoard(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("!hasRole('VIEWER')")
    public ResponseEntity<Void> deleteProject(@PathVariable String id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }
}
