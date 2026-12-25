package com.devtrack.service;

import com.devtrack.model.Project;
import com.devtrack.repository.ProjectRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ProjectService projectService;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String username, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    @Test
    void getProjectById_deniesNonMember() {
        loginAs("stranger", "DEVELOPER");
        Project project = new Project();
        project.setId("p1");
        project.setOwnerUsername("sai");

        when(projectRepository.findById("p1")).thenReturn(Optional.of(project));

        assertThrows(AccessDeniedException.class, () -> projectService.getProjectById("p1"));
    }

    @Test
    void addMember_allowsOwnerAndNotifiesMember() {
        loginAs("sai", "DEVELOPER");
        Project project = new Project();
        project.setId("p1");
        project.setName("WeatherGPT");
        project.setOwnerUsername("sai");

        when(projectRepository.findById("p1")).thenReturn(Optional.of(project));
        when(projectRepository.save(project)).thenReturn(project);

        Project updated = projectService.addMember("p1", "alex");

        assertTrue(updated.getMemberUsernames().contains("alex"));
        verify(notificationService).notify("alex", "You were added to project: WeatherGPT");
    }

    @Test
    void deleteProject_deniesMemberWhoIsNotOwner() {
        loginAs("alex", "DEVELOPER");
        Project project = new Project();
        project.setId("p1");
        project.setOwnerUsername("sai");
        project.getMemberUsernames().add("alex");

        when(projectRepository.findById("p1")).thenReturn(Optional.of(project));

        assertThrows(AccessDeniedException.class, () -> projectService.deleteProject("p1"));
        verify(projectRepository, never()).deleteById(any());
    }
}
