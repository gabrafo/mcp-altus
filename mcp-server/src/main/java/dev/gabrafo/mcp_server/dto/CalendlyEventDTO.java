package dev.gabrafo.mcp_server.dto;

public record CalendlyEventDTO(
    String bookingUrl,
    String eventType,
    String owner,
    String createdAt,
    String status
) {
}

