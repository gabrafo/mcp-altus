package dev.gabrafo.mcp_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public record UpdateCardRequest(
        @JsonProperty("card_id")
        String cardId,
        String title,
        Map<String, Object> fields
) {
}
