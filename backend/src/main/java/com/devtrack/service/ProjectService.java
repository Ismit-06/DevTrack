package com.devtrack.service;

import com.devtrack.exception.TaskNotFoundException;
import com.devtrack.model.Project;
import com.devtrack.repository.ProjectRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final NotificationService notificationService;

    public ProjectService(ProjectRepository projectRepository, NotificationService notificationService) {
        this.projectRepository = projectRepository;
        this.notificationService = notificationService;
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private void ensureMemberOrOwner(Project project) {
        String user = currentUsername();
        boolean allowed = isAdmin()
                || (user != null && user.equals(project.getOwnerUsername()))
                || (user != null && project.getMemberUsernames().contains(user));
        if (!allowed) {
            throw new AccessDeniedException("You do not have access to this project");
        }
    }

    private void ensureOwnerOrAdmin(Project project) {
        String user = currentUsername();
        boolean allowed = isAdmin()
                || (user != null && user.equals(project.getOwnerUsername()));
        if (!allowed) {
            throw new AccessDeniedException("Only the project owner or admin can perform this action");
        }
    }

    public Project createProject(Project project) {
        project.setOwnerUsername(currentUsername());
        return projectRepository.save(project);
    }

    public List<Project> getMyProjects() {
        String user = currentUsername();
        if (isAdmin()) {
            return projectRepository.findAll();
        }
        return projectRepository.findByOwnerUsernameOrMemberUsernamesContaining(user, user);
    }

    public Project getProjectById(String id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        ensureMemberOrOwner(project);
        return project;
    }

    public Project updateProject(String id, Project updated) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        ensureOwnerOrAdmin(project);
        project.setName(updated.getName());
        project.setDescription(updated.getDescription());
        project.setDeadline(updated.getDeadline());
        return projectRepository.save(project);
    }

    public Project addMember(String projectId, String username) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new TaskNotFoundException(projectId));
        ensureOwnerOrAdmin(project);
        if (!project.getMemberUsernames().contains(username)) {
            project.getMemberUsernames().add(username);
            notificationService.notify(username, "You were added to project: " + project.getName());
        }
        return projectRepository.save(project);
    }

    public Project removeMember(String projectId, String username) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new TaskNotFoundException(projectId));
        ensureOwnerOrAdmin(project);
        project.getMemberUsernames().remove(username);
        return projectRepository.save(project);
    }

    public void deleteProject(String id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        ensureOwnerOrAdmin(project);
        projectRepository.deleteById(project.getId());
    }
}
