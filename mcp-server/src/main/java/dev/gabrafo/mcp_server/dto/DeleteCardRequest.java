package dev.gabrafo.mcp_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DeleteCardRequest(
        @JsonProperty("card_id")
        String cardId
) {
}
