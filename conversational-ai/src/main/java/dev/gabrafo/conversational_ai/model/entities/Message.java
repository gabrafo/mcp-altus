package dev.gabrafo.conversational_ai.model.entities;

import dev.gabrafo.conversational_ai.model.enums.Role;

import java.time.LocalDateTime;

public class Message {
    private Role from; // "user" ou "bot"
    private String text;
    private LocalDateTime timestamp;

    public Message() {}

    public Message(Role from, String text) {
        this.from = from;
        this.text = text;
        this.timestamp = LocalDateTime.now();
    }

    // Getters e setters
    public Role getFrom() { return from; }
    public void setFrom(Role from) { this.from = from; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
