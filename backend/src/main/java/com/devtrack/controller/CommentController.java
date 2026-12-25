package com.devtrack.controller;

import com.devtrack.model.Comment;
import com.devtrack.model.Task;
import com.devtrack.repository.CommentRepository;
import com.devtrack.service.NotificationService;
import com.devtrack.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks/{taskId}/comments")
public class CommentController {

    private final CommentRepository commentRepository;
    private final TaskService taskService;
    private final NotificationService notificationService;

    public CommentController(
            CommentRepository commentRepository,
            TaskService taskService,
            NotificationService notificationService) {
        this.commentRepository = commentRepository;
        this.taskService = taskService;
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<Comment> getComments(@PathVariable String taskId) {
        taskService.getTaskById(taskId);
        return commentRepository.findByTaskIdOrderByCreatedAtAsc(taskId);
    }

    @PostMapping
    @PreAuthorize("!hasRole('VIEWER')")
    public Comment addComment(
            @PathVariable String taskId,
            @Valid @RequestBody Comment comment,
            Authentication auth) {
        Task task = taskService.getTaskById(taskId);
        comment.setTaskId(taskId);
        comment.setAuthorUsername(auth.getName());
        Comment saved = commentRepository.save(comment);

        if (task.getAssigneeUsername() != null && !task.getAssigneeUsername().equals(auth.getName())) {
            notificationService.notify(
                    task.getAssigneeUsername(),
                    auth.getName() + " commented on task: " + task.getTitle());
        }
        return saved;
    }
}
