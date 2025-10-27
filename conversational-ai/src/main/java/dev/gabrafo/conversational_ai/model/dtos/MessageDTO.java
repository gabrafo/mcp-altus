package dev.gabrafo.conversational_ai.model.dtos;

import java.time.LocalDateTime;

public record MessageDTO(
        String text,
        LocalDateTime timestamp
) {
}
