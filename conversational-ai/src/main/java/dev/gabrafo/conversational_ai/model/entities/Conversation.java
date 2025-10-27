package dev.gabrafo.conversational_ai.model.entities;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.FieldType;
import org.springframework.data.mongodb.core.mapping.MongoId;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Document(collection = "conversations")
public class Conversation {

    @MongoId(FieldType.OBJECT_ID)
    private String id;

    @Indexed(unique = true)
    private UUID userId;

    private List<Message> messages = new ArrayList<>(); // Histórico da conversa

    // Construtores
    public Conversation() {}

    public Conversation(UUID userId) {
        this.userId = userId;
    }

    public Conversation(UUID userId, List<Message> messages) {
        this.userId = userId;
        this.messages = messages;
    }

    // Getters e setters
    public String getId() { return id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public List<Message> getMessages() { return messages; }
    public void setMessages(List<Message> messages) { this.messages = messages; }

    public void addMessage(Message message) {
        this.messages.add(message);
    }
}