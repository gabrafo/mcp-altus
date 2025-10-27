package dev.gabrafo.mcp_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

public record CreateCardRequest(
        String title,
        @JsonProperty("pipe_id")
        String pipeId,
        @JsonProperty("phase_id")
        String phaseId,
        Map<String, Object> fields
) {
    // Campos disponíveis no start form:
    // - nome_do_contato (short_text) - OBRIGATÓRIO
    // - telefone (phone) - OBRIGATÓRIO
    // - email_profissional (email) - OBRIGATÓRIO
    // - empresa (short_text) - OBRIGATÓRIO
    // - ind_stria (select) - OBRIGATÓRIO
    // - valor_do_neg_cio (currency) - OBRIGATÓRIO
    // - necessidade (long_text) - OBRIGATÓRIO
    // - interesse_confirmado (checklist_vertical) - OBRIGATÓRIO
    // - meeting_link (short_text) - OPCIONAL
}

