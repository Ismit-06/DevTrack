package com.devtrack.repository;

import com.devtrack.enums.TaskPriority;
import com.devtrack.enums.TaskStatus;
import com.devtrack.model.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends MongoRepository<Task,String> {
    List<Task> findByCompleted(boolean completed);
    Page<Task> findByCompleted(boolean completed, Pageable pageable);

    List<Task> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(String title,String description);
    Page<Task> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String title,
            String description,
            Pageable pageable
    );

    List<Task> findByUsername(String username);
    Page<Task> findByUsername(String username, Pageable pageable);
    Optional<Task> findByIdAndUsername(String id, String username);
    List<Task> findByUsernameAndCompleted(String username, boolean completed);
    Page<Task> findByUsernameAndCompleted(String username, boolean completed, Pageable pageable);
    List<Task> findByUsernameAndStatus(String username, TaskStatus status);
    List<Task> findByUsernameAndPriority(String username, TaskPriority priority);
    List<Task> findByProjectId(String projectId);
    List<Task> findByAssigneeUsername(String assigneeUsername);
    List<Task> findByUsernameAndTitleContainingIgnoreCaseOrUsernameAndDescriptionContainingIgnoreCase(
            String username1, String title, String username2, String description);
    Page<Task> findByUsernameAndTitleContainingIgnoreCaseOrUsernameAndDescriptionContainingIgnoreCase(
            String username1, String title, String username2, String description, Pageable pageable);

}
