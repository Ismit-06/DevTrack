package com.devtrack.controller;

import com.devtrack.dto.ChatMessage;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.time.Instant;

@Controller
public class ChatController {

    private final SimpMessagingTemplate messagingTemplate;

    public ChatController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat.send")
    public void sendPrivateMessage(ChatMessage message) {
        if (message == null
                || message.getSender() == null || message.getSender().isBlank()
                || message.getRecipient() == null || message.getRecipient().isBlank()
                || message.getContent() == null || message.getContent().isBlank()) {
            return;
        }
        message.setTimestamp(Instant.now());
        messagingTemplate.convertAndSend("/topic/chat." + message.getRecipient(), message);
        if (!message.getSender().equals(message.getRecipient())) {
            messagingTemplate.convertAndSend("/topic/chat." + message.getSender(), message);
        }
    }
}
