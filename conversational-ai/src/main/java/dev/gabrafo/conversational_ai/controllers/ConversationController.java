package dev.gabrafo.conversational_ai.controllers;

import dev.gabrafo.conversational_ai.model.dtos.ConversationDTO;
import dev.gabrafo.conversational_ai.model.entities.Conversation;
import dev.gabrafo.conversational_ai.model.enums.Role;
import dev.gabrafo.conversational_ai.services.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
@Tag(name = "Conversations")
public class ConversationController {

    public static final String USER_ID_HEADER = "X-User-Id";

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @Operation(
            summary = "Adiciona uma mensagem ou inicia uma conversa",
            description = "Recebe o ID do usuário via header X-User-Id (gera um novo se ausente) e uma mensagem no corpo. O Gemini processa a mensagem e pode usar ferramentas do Pipefy via MCP Server.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Conversa atualizada ou criada com resposta do Gemini",
                            content = @Content(schema = @Schema(implementation = Conversation.class))),
                    @ApiResponse(responseCode = "400", description = "Entrada inválida")
            }
    )
    @PostMapping
    public ResponseEntity<Conversation> addMessage(
            @Parameter(description = "UUID do usuário. Se vazio, um novo será gerado.")
            @RequestHeader(name = USER_ID_HEADER, required = false) String userIdHeader,
            @RequestBody ConversationDTO dto
    ) {
        String userId = userIdHeader;
        if (userId == null || userId.isBlank()) {
            userId = UUID.randomUUID().toString();
        }

        Conversation conversation = conversationService.addMessageOrStartConversation(
                dto, UUID.fromString(userId));

        return ResponseEntity.ok()
                .header(USER_ID_HEADER, userId)
                .body(conversation);
    }

    @Operation(
            summary = "Busca uma conversa por ID do usuário",
            description = "Retorna o histórico completo da conversa de um usuário",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Conversa encontrada",
                            content = @Content(schema = @Schema(implementation = Conversation.class))),
                    @ApiResponse(responseCode = "404", description = "Conversa não encontrada")
            }
    )
    @GetMapping("/{userId}")
    public ResponseEntity<Conversation> getConversation(
            @Parameter(description = "UUID do usuário")
            @PathVariable String userId
    ) {
        Conversation conversation = conversationService.getConversationByUserId(UUID.fromString(userId));
        if (conversation == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(conversation);
    }

    @Operation(
            summary = "Limpa o histórico de conversa de um usuário",
            description = "Remove todas as mensagens e limpa a memória do Gemini para o usuário",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Conversa limpa com sucesso"),
                    @ApiResponse(responseCode = "400", description = "ID de usuário inválido")
            }
    )
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> clearConversation(
            @Parameter(description = "UUID do usuário")
            @PathVariable String userId
    ) {
        conversationService.clearConversation(UUID.fromString(userId));
        return ResponseEntity.noContent().build();
    }
}

