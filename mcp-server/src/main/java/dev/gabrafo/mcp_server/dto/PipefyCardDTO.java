package dev.gabrafo.mcp_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record PipefyCardDTO(
        String id,
        String title,
        @JsonProperty("pipe_id")
        String pipeId,
        @JsonProperty("phase_id")
        String phaseId,
        @JsonProperty("created_at")
        String createdAt,
        @JsonProperty("updated_at")
        String updatedAt,
        List<PipefyFieldDTO> fields
) {
}
