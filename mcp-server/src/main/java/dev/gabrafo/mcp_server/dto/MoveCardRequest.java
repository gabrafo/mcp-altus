package dev.gabrafo.mcp_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MoveCardRequest(
        @JsonProperty("card_id")
        String cardId,
        @JsonProperty("destination_phase_id")
        String destinationPhaseId
) {
    // Fases disponíveis:
    // - 340743010: Prospecção
    // - 340743015: Apresentação
    // - 340743011: Proposta
    // - 340743014: Negociação
    // - 340743016: Follow up
    // - 340743012: Ganho
    // - 340743013: Perdido
}
