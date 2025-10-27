package dev.gabrafo.conversational_ai.services;

import dev.gabrafo.conversational_ai.clients.GeminiAiClient;
import dev.gabrafo.conversational_ai.model.dtos.ConversationDTO;
import dev.gabrafo.conversational_ai.model.entities.Conversation;
import dev.gabrafo.conversational_ai.model.entities.Message;
import dev.gabrafo.conversational_ai.model.enums.Role;
import dev.gabrafo.conversational_ai.repositories.ConversationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço responsável por gerenciar conversas e integrar com o Gemini AI.
 */
@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final GeminiAiClient geminiClient;

    public ConversationService(ConversationRepository conversationRepository, GeminiAiClient geminiClient) {
        this.conversationRepository = conversationRepository;
        this.geminiClient = geminiClient;
    }

    /**
     * Adiciona uma mensagem à conversa ou inicia uma nova conversa.
     * O Gemini processa a mensagem e pode usar tools do MCP Server.
     *
     * @param dto DTO contendo o histórico de mensagens
     * @param userId ID do usuário
     * @return Conversa atualizada com a resposta do Gemini
     */
    @Transactional
    public Conversation addMessageOrStartConversation(ConversationDTO dto, UUID userId) {
        // Busca ou cria nova conversa
        Conversation conversation = conversationRepository.findByUserId(userId)
                .orElse(new Conversation(userId));

        // Extrai a última mensagem do histórico (mensagem do usuário)
        if (dto.messageHistory() == null || dto.messageHistory().isEmpty()) {
            throw new IllegalArgumentException("Message history cannot be empty");
        }

        String userMessageText = dto.messageHistory()
                .getLast()
                .text();

        // Adiciona a mensagem do usuário à conversa
        Message userMessage = new Message(Role.USER, userMessageText);
        conversation.addMessage(userMessage);

        // Processa a mensagem com o Gemini (que pode usar MCP tools)
        // Passa o histórico ANTES da nova mensagem para o Gemini ter contexto
        String geminiResponse = geminiClient.chat(conversation.getMessages(), userMessageText);

        // Adiciona a resposta do Gemini à conversa
        Message assistantMessage = new Message(Role.ASSISTANT, geminiResponse);
        conversation.addMessage(assistantMessage);

        // Salva a conversa atualizada
        return conversationRepository.save(conversation);
    }

    /**
     * Busca uma conversa por ID do usuário
     *
     * @param userId ID do usuário
     * @return Conversa encontrada ou null
     */
    public Conversation getConversationByUserId(UUID userId) {
        return conversationRepository.findByUserId(userId).orElse(null);
    }

    /**
     * Limpa o histórico de conversa de um usuário
     *
     * @param userId ID do usuário
     */
    @Transactional
    public void clearConversation(UUID userId) {
        conversationRepository.findByUserId(userId)
                .ifPresent(conversationRepository::delete);
    }
}

