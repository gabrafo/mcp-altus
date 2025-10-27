package dev.gabrafo.conversational_ai.clients;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client para comunicação com o MCP Server usando Spring AI MCP Boot Starter.
 * Gerencia ferramentas de CRM (Pipefy) e Google Calendar.
 *
 * Baseado na documentação oficial:
 * https://docs.spring.ai/reference/api/mcp/mcp-client-boot-starter-docs.html
 *
 * O Spring AI MCP Boot Starter gerencia automaticamente:
 * - Conexão SSE HTTP (Server-Sent Events)
 * - Protocolo JSON-RPC 2.0
 * - Lifecycle da sessão
 * - Tratamento de erros
 * - Auto-configuração dos clients MCP
 */
@Component
public class McpToolsClient {

    private static final Logger log = LoggerFactory.getLogger(McpToolsClient.class);

    private final List<McpSyncClient> mcpClients;
    private final boolean mcpEnabled;

    public McpToolsClient(@Autowired(required = false) List<McpSyncClient> mcpClients,
                          @Value("${spring.ai.mcp.client.enabled:true}") boolean mcpEnabled) {
        this.mcpClients = mcpClients != null ? mcpClients : List.of();
        this.mcpEnabled = mcpEnabled;
        log.info("Inicializando McpToolsClient - Enabled: {}, Clients disponíveis: {}",
                 mcpEnabled, this.mcpClients.size());

        // Log dos clients disponíveis
        this.mcpClients.forEach(client ->
            log.info("  - MCP Client configurado: {}", client.getClass().getSimpleName())
        );
    }

    /**
     * Obtém o primeiro client MCP disponível (no nosso caso, o client do Pipefy).
     */
    private McpSyncClient getMcpClient() {
        if (mcpClients.isEmpty()) {
            throw new IllegalStateException("Nenhum MCP Client configurado");
        }
        return mcpClients.get(0);
    }

    /**
     * Chama uma ferramenta no servidor MCP usando o Spring AI MCP Client.
     */
    public String callTool(String toolName, Map<String, Object> arguments) {
        if (!mcpEnabled || mcpClients.isEmpty()) {
            log.warn("MCP Client está desabilitado ou não configurado. Retornando mensagem de simulação.");
            return formatMcpDisabledMessage(toolName);
        }

        log.info("=== Chamando ferramenta MCP: {} ===", toolName);
        log.info("Argumentos: {}", arguments);
        log.debug("MCP Client class: {}", getMcpClient().getClass().getName());

        try {
            McpSyncClient client = getMcpClient();

            // Cria a requisição de chamada de ferramenta
            McpSchema.CallToolRequest request = new McpSchema.CallToolRequest(
                    toolName,
                    arguments != null ? arguments : Map.of()
            );

            log.debug("Enviando requisição para MCP Server...");
            // Chama a ferramenta usando o client síncrono
            McpSchema.CallToolResult result = client.callTool(request);
            log.debug("Resposta recebida do MCP Server");

            // Processa o resultado
            if (result != null && result.content() != null && !result.content().isEmpty()) {
                // Extrai o conteúdo da resposta
                List<McpSchema.Content> contents = result.content();
                StringBuilder response = new StringBuilder();

                for (McpSchema.Content content : contents) {
                    if (content instanceof McpSchema.TextContent textContent) {
                        response.append(textContent.text());
                    } else if (content instanceof McpSchema.ImageContent imageContent) {
                        response.append("[Imagem: ").append(imageContent.mimeType()).append("]");
                    } else if (content instanceof McpSchema.EmbeddedResource) {
                        response.append("[Recurso embarcado]");
                    }
                }

                String responseStr = response.toString();
                log.info("Resposta do MCP: {}", responseStr);
                return responseStr;
            }

            log.warn("Resposta vazia do MCP para ferramenta: {}", toolName);
            return "Operação executada com sucesso (sem retorno de dados)";

        } catch (Exception e) {
            log.error("Erro ao chamar ferramenta {} no MCP", toolName, e);
            log.error("Tipo de erro: {}", e.getClass().getSimpleName());
            log.error("Mensagem: {}", e.getMessage());
            return formatErrorMessage(toolName, e);
        }
    }

    /**
     * Lista todas as ferramentas disponíveis no servidor MCP.
     */
    public List<McpSchema.Tool> listAvailableTools() {
        if (!mcpEnabled || mcpClients.isEmpty()) {
            log.warn("MCP Client está desabilitado ou não configurado.");
            return List.of();
        }

        try {
            McpSyncClient client = getMcpClient();
            McpSchema.ListToolsResult result = client.listTools();

            if (result != null && result.tools() != null) {
                log.info("Ferramentas disponíveis: {}", result.tools().size());
                result.tools().forEach(tool ->
                    log.debug("  - {}: {}", tool.name(), tool.description())
                );
                return result.tools();
            }
        } catch (Exception e) {
            log.error("Erro ao listar ferramentas do MCP", e);
        }

        return List.of();
    }

    /**
     * Lista os campos disponíveis em uma fase específica do Pipefy (dinâmico)
     */
    public String listFieldsDynamic(String phaseId) {
        if (phaseId == null || phaseId.isEmpty()) {
            log.warn("listFieldsDynamic chamado sem phaseId");
            return "É necessário informar o phaseId para listar os campos.";
        }

        Map<String, Object> args = Map.of("phaseId", phaseId);
        return callTool("listFieldsDynamic", args);
    }

    /**
     * Formata mensagem de erro amigável sem expor detalhes técnicos
     */
    private String formatErrorMessage(String toolName, Throwable e) {
        if (e != null) {
            log.error("Formatando erro para tool: {}", toolName, e);
        }
        return switch (toolName) {
            case "createCard" -> "Não foi possível criar o card no momento. O sistema Pipefy pode estar indisponível.";
            case "getCard" -> "Não foi possível buscar as informações do card.";
            case "listCards" -> "Não foi possível listar os cards.";
            case "updateCard" -> "Não foi possível atualizar o card.";
            case "moveCard" -> "Não foi possível mover o card.";
            case "deleteCard" -> "Não foi possível deletar o card.";
            case "searchCards" -> "Não foi possível realizar a busca de cards.";
            case "createComment" -> "Não foi possível adicionar o comentário.";
            case "setCardDueDate" -> "Não foi possível definir a data de vencimento.";
            case "addLabelsToCard" -> "Não foi possível adicionar as etiquetas.";
            case "listPhases" -> "Não foi possível listar as fases do pipeline.";
            case "listLabels" -> "Não foi possível listar as etiquetas.";
            case "listFields" -> "Não foi possível listar os campos disponíveis.";
            case "listIndustries" -> "Não foi possível listar as indústrias.";
            default -> "Não foi possível executar a operação solicitada no Pipefy.";
        };
    }

    /**
     * Mensagem quando MCP está desabilitado
     */
    private String formatMcpDisabledMessage(String toolName) {
        return switch (toolName) {
            case "createCard" -> "Card seria criado no Pipefy (MCP Server desabilitado no momento).";
            case "getCard" -> "Informações do card (MCP Server desabilitado no momento).";
            case "listCards" -> "Lista de cards (MCP Server desabilitado no momento).";
            case "updateCard" -> "Card seria atualizado (MCP Server desabilitado no momento).";
            case "moveCard" -> "Card seria movido (MCP Server desabilitado no momento).";
            case "deleteCard" -> "Card seria deletado (MCP Server desabilitado no momento).";
            case "searchCards" -> "Resultados da busca (MCP Server desabilitado no momento).";
            case "createComment" -> "Comentário seria adicionado (MCP Server desabilitado no momento).";
            case "setCardDueDate" -> "Data de vencimento seria definida (MCP Server desabilitado no momento).";
            case "addLabelsToCard" -> "Etiquetas seriam adicionadas (MCP Server desabilitado no momento).";
            case "listPhases" -> "Fases do pipeline (MCP Server desabilitado no momento).";
            case "listLabels" -> "Etiquetas disponíveis (MCP Server desabilitado no momento).";
            case "listFields" -> "Campos disponíveis (MCP Server desabilitado no momento).";
            case "listIndustries" -> "Indústrias disponíveis (MCP Server desabilitado no momento).";
            default -> "Operação registrada (MCP Server desabilitado no momento).";
        };
    }

    // ========== Métodos públicos para operações do Pipefy ==========


    public String createCard(String title, String phaseId, Map<String, Object> fields) {
        log.info("createCard chamado: title={}, phaseId={}, fields={}", title, phaseId, fields);

        Map<String, Object> args = new HashMap<>();
        if (title != null) args.put("title", title);
        if (phaseId != null) args.put("phaseId", phaseId);
        if (fields != null) args.put("fields", fields);

        return callTool("createCard", args);
    }

    public String listCards(String phaseId) {
        Map<String, Object> args = new HashMap<>();
        if (phaseId != null && !phaseId.isEmpty()) {
            args.put("phaseId", phaseId);
        }
        return callTool("listCards", args);
    }

    public String getCard(String cardId) {
        return callTool("getCard", Map.of("cardId", cardId));
    }

    public String updateCard(String cardId, String title, Map<String, Object> fields) {
        Map<String, Object> args = new HashMap<>();
        args.put("cardId", cardId);
        if (title != null && !title.isEmpty()) {
            args.put("title", title);
        }
        if (fields != null && !fields.isEmpty()) {
            args.put("fields", fields);
        }
        return callTool("updateCard", args);
    }

    public String moveCard(String cardId, String destinationPhaseId) {
        return callTool("moveCard", Map.of(
                "cardId", cardId,
                "destinationPhaseId", destinationPhaseId
        ));
    }

    public String deleteCard(String cardId) {
        return callTool("deleteCard", Map.of("cardId", cardId));
    }

    public String listPhases() {
        return callTool("listPhases", Map.of());
    }

    public String listFields() {
        return callTool("listFields", Map.of());
    }

    public String listIndustries() {
        return callTool("listIndustries", Map.of());
    }

    public String createComment(String cardId, String text) {
        return callTool("createComment", Map.of(
                "cardId", cardId,
                "text", text
        ));
    }

    public String setCardDueDate(String cardId, String dueDate) {
        return callTool("setCardDueDate", Map.of(
                "cardId", cardId,
                "dueDate", dueDate
        ));
    }

    public String addLabelsToCard(String cardId, List<String> labelIds) {
        return callTool("addLabelsToCard", Map.of(
                "cardId", cardId,
                "labelIds", labelIds
        ));
    }

    public String listLabels() {
        return callTool("listLabels", Map.of());
    }

    public String searchCards(String searchTerm) {
        return callTool("searchCards", Map.of("searchTerm", searchTerm));
    }

    // Calendly Tools

    public String createSchedulingLink(String leadName, String leadCompany) {
        return callTool("createSchedulingLink", Map.of(
                "leadName", leadName,
                "leadCompany", leadCompany
        ));
    }
}

