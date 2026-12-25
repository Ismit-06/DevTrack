package com.devtrack.service;

import com.devtrack.exception.TaskNotFoundException;
import com.devtrack.model.Notification;
import com.devtrack.repository.NotificationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }

    public void notify(String recipientUsername, String message) {
        if (recipientUsername == null || recipientUsername.isBlank()) {
            return;
        }
        notificationRepository.save(new Notification(recipientUsername, message));
    }

    public List<Notification> getMyNotifications() {
        return notificationRepository.findByRecipientUsernameOrderByCreatedAtDesc(currentUsername());
    }

    public Notification markAsRead(String id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        if (!notification.getRecipientUsername().equals(currentUsername())) {
            throw new AccessDeniedException("Cannot access another user's notification");
        }
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    public void markAllAsRead() {
        List<Notification> list = getMyNotifications();
        for (Notification n : list) {
            n.setRead(true);
        }
        notificationRepository.saveAll(list);
    }
}
