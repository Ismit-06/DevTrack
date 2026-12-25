package com.devtrack.repository;

import com.devtrack.model.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    List<Notification> findByRecipientUsernameOrderByCreatedAtDesc(String recipientUsername);
}
