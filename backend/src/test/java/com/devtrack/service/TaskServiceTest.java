package com.devtrack.service;

import com.devtrack.dto.TaskResponse;
import com.devtrack.enums.TaskStatus;
import com.devtrack.exception.TaskNotFoundException;
import com.devtrack.model.Project;
import com.devtrack.model.Task;
import com.devtrack.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private TaskService taskService;

    @Test
    void getTaskById_returnsTask_whenFound() {
        Task task = new Task("1", "Learn JUnit", "Write unit tests", false);
        when(taskRepository.findById("1")).thenReturn(Optional.of(task));

        Task result = taskService.getTaskById("1");

        assertEquals("Learn JUnit", result.getTitle());
        verify(taskRepository).findById("1");
    }

    @Test
    void getTaskById_throwsTaskNotFoundException_whenMissing() {
        when(taskRepository.findById("99")).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.getTaskById("99"));
    }

    @Test
    void toggleTaskCompletion_flipsCompletedFlagAndStatus() {
        Task task = new Task("1", "Learn Mockito", "Mock repository", false);
        when(taskRepository.findById("1")).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        Task updated = taskService.toggleTaskCompletion("1");

        assertTrue(updated.isCompleted());
        assertEquals(TaskStatus.DONE, updated.getStatus());
        verify(taskRepository).save(task);
    }

    @Test
    void updateTaskStatus_syncsCompletedWhenMovedToDone() {
        Task task = new Task("1", "Kanban Card", "Move to done", false);
        when(taskRepository.findById("1")).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        Task updated = taskService.updateTaskStatus("1", TaskStatus.DONE);

        assertEquals(TaskStatus.DONE, updated.getStatus());
        assertTrue(updated.isCompleted());
    }

    @Test
    void getProjectBoard_groupsTasksByAllFourStatuses() {
        Project project = new Project();
        project.setId("p1");
        project.setName("WeatherGPT");

        Task t1 = new Task("1", "Design UI", "", false);
        t1.setStatus(TaskStatus.TO_DO);
        Task t2 = new Task("2", "Build API", "", false);
        t2.setStatus(TaskStatus.IN_PROGRESS);

        when(projectService.getProjectById("p1")).thenReturn(project);
        when(taskRepository.findByProjectId("p1")).thenReturn(List.of(t1, t2));

        Map<TaskStatus, List<TaskResponse>> board = taskService.getProjectBoard("p1");

        assertEquals(1, board.get(TaskStatus.TO_DO).size());
        assertEquals(1, board.get(TaskStatus.IN_PROGRESS).size());
        assertEquals(0, board.get(TaskStatus.IN_REVIEW).size());
        assertEquals(0, board.get(TaskStatus.DONE).size());
    }
}
