package dev.gabrafo.conversational_ai.model.dtos;

import java.util.List;

public record ConversationDTO(
        List<MessageDTO> messageHistory
) {
}
