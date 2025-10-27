package dev.gabrafo.mcp_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PipefyFieldDTO(
        String name,
        String value,
        @JsonProperty("field_id")
        String fieldId
) {
}
