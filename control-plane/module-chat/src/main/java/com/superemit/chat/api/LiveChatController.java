package com.superemit.chat.api;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.UUID;

@Controller
public class LiveChatController {

    @MessageMapping("/chat.send.{streamId}")
    @SendTo("/topic/live.{streamId}")
    public ChatMessageEvent sendMessage(
            @DestinationVariable UUID streamId,
            ChatMessageRequest req
    ) {
        String sanitized = req.content() != null ? req.content().trim() : "";
        if (sanitized.length() > 500) {
            sanitized = sanitized.substring(0, 500);
        }
        return new ChatMessageEvent(
                UUID.randomUUID(),
                streamId,
                req.senderName() != null && !req.senderName().isBlank() ? req.senderName() : "Viewer",
                sanitized,
                Instant.now()
        );
    }

    public record ChatMessageRequest(String senderName, String content) {
    }

    public record ChatMessageEvent(UUID id, UUID streamId, String senderName, String content, Instant sentAt) {
    }
}
