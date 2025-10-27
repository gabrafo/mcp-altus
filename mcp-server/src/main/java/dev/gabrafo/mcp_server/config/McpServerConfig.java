package dev.gabrafo.mcp_server.config;

import dev.gabrafo.mcp_server.tools.CalendlyTools;
import dev.gabrafo.mcp_server.tools.PipefyTools;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Configuration
public class McpServerConfig {

    @Bean
    public List<McpServerFeatures.AsyncToolSpecification> asyncToolsRegistry(
            PipefyTools pipefyTools,
            CalendlyTools calendlyTools) {

        // Registry de todas as ferramentas disponíveis (CRM + Calendly)
        List<McpServerFeatures.AsyncToolSpecification> tools = new ArrayList<>();

        // 1. createCard
        String createCardSchema = """
            {
              "type": "object",
              "properties": {
                "title": {"type": "string"},
                "phaseId": {"type": "string"},
                "fields": {"type": "object"}
              },
              "required": ["title", "phaseId", "fields"]
            }
            """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
            new McpSchema.Tool("createCard", "Cria um novo card no Pipefy", createCardSchema),
            (exchange, arguments) -> {
                String title = (String) arguments.get("title");
                String phaseId = (String) arguments.get("phaseId");
                @SuppressWarnings("unchecked")
                Map<String, Object> fields = (Map<String, Object>) arguments.get("fields");

                return Mono.fromCallable(() -> pipefyTools.createCard(title, phaseId, fields))
                    .map(result -> new McpSchema.CallToolResult(
                        List.of(new McpSchema.TextContent(result)),
                        false
                    ));
            }
        ));

        // 2. getCard
        String getCardSchema = """
            {
              "type": "object",
              "properties": {
                "cardId": {"type": "string"}
              },
              "required": ["cardId"]
            }
            """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
            new McpSchema.Tool("getCard", "Busca um card pelo ID", getCardSchema),
            (exchange, arguments) -> {
                String cardId = (String) arguments.get("cardId");
                return Mono.fromCallable(() -> pipefyTools.getCard(cardId))
                    .map(result -> new McpSchema.CallToolResult(
                        List.of(new McpSchema.TextContent(result)),
                        false
                    ));
            }
        ));

        // 3. listCards
        String listCardsSchema = """
            {
              "type": "object",
              "properties": {
                "phaseId": {"type": "string"}
              }
            }
            """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
            new McpSchema.Tool("listCards", "Lista cards de uma fase", listCardsSchema),
            (exchange, arguments) -> {
                String phaseId = (String) arguments.get("phaseId");
                return Mono.fromCallable(() -> pipefyTools.listCards(phaseId))
                    .map(result -> new McpSchema.CallToolResult(
                        List.of(new McpSchema.TextContent(result)),
                        false
                    ));
            }
        ));

        // 4. updateCard
        String updateCardSchema = """
            {
              "type": "object",
              "properties": {
                "cardId": {"type": "string"},
                "title": {"type": "string"},
                "fields": {"type": "object"}
              },
              "required": ["cardId"]
            }
            """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
            new McpSchema.Tool("updateCard", "Atualiza um card", updateCardSchema),
            (exchange, arguments) -> {
                String cardId = (String) arguments.get("cardId");
                String title = (String) arguments.get("title");
                @SuppressWarnings("unchecked")
                Map<String, Object> fields = (Map<String, Object>) arguments.get("fields");

                return Mono.fromCallable(() -> pipefyTools.updateCard(cardId, title, fields))
                    .map(result -> new McpSchema.CallToolResult(
                        List.of(new McpSchema.TextContent(result)),
                        false
                    ));
            }
        ));

        // 5. moveCard
        String moveCardSchema = """
            {
              "type": "object",
              "properties": {
                "cardId": {"type": "string"},
                "destinationPhaseId": {"type": "string"}
              },
              "required": ["cardId", "destinationPhaseId"]
            }
            """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
            new McpSchema.Tool("moveCard", "Move um card para outra fase", moveCardSchema),
            (exchange, arguments) -> {
                String cardId = (String) arguments.get("cardId");
                String destinationPhaseId = (String) arguments.get("destinationPhaseId");

                return Mono.fromCallable(() -> pipefyTools.moveCard(cardId, destinationPhaseId))
                    .map(result -> new McpSchema.CallToolResult(
                        List.of(new McpSchema.TextContent(result)),
                        false
                    ));
            }
        ));

        // 6. deleteCard
        String deleteCardSchema = """
            {
              "type": "object",
              "properties": {
                "cardId": {"type": "string"}
              },
              "required": ["cardId"]
            }
            """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
            new McpSchema.Tool("deleteCard", "Deleta um card", deleteCardSchema),
            (exchange, arguments) -> {
                String cardId = (String) arguments.get("cardId");
                return Mono.fromCallable(() -> pipefyTools.deleteCard(cardId))
                    .map(result -> new McpSchema.CallToolResult(
                        List.of(new McpSchema.TextContent(result)),
                        false
                    ));
            }
        ));

        // 7. listFieldsDynamic
        String listInitialFieldsSchema = """
        {
          "type": "object",
          "properties": {
            "phaseId": {"type": "string"}
          },
          "required": ["phaseId"]
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("listFieldsDynamic", "Lista os campos do formulário inicial para criação de card", listInitialFieldsSchema),
                (exchange, arguments) -> {
                    String phaseId = (String) arguments.get("phaseId");
                    return Mono.fromCallable(() -> pipefyTools.listFieldsDynamic(phaseId))
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 8. createComment
        String createCommentSchema = """
        {
          "type": "object",
          "properties": {
            "cardId": {"type": "string"},
            "text": {"type": "string"}
          },
          "required": ["cardId", "text"]
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("createComment", "Adiciona um comentário em um card", createCommentSchema),
                (exchange, arguments) -> {
                    String cardId = (String) arguments.get("cardId");
                    String text = (String) arguments.get("text");
                    return Mono.fromCallable(() -> pipefyTools.createComment(cardId, text))
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 9. setCardDueDate
        String setDueDateSchema = """
        {
          "type": "object",
          "properties": {
            "cardId": {"type": "string"},
            "dueDate": {"type": "string"}
          },
          "required": ["cardId", "dueDate"]
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("setCardDueDate", "Define data de vencimento para um card", setDueDateSchema),
                (exchange, arguments) -> {
                    String cardId = (String) arguments.get("cardId");
                    String dueDate = (String) arguments.get("dueDate");
                    return Mono.fromCallable(() -> pipefyTools.setCardDueDate(cardId, dueDate))
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 10. addLabelsToCard
        String addLabelsSchema = """
        {
          "type": "object",
          "properties": {
            "cardId": {"type": "string"},
            "labelIds": {"type": "array", "items": {"type": "string"}}
          },
          "required": ["cardId", "labelIds"]
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("addLabelsToCard", "Adiciona etiquetas a um card", addLabelsSchema),
                (exchange, arguments) -> {
                    String cardId = (String) arguments.get("cardId");
                    @SuppressWarnings("unchecked")
                    List<String> labelIds = (List<String>) arguments.get("labelIds");
                    return Mono.fromCallable(() -> pipefyTools.addLabelsToCard(cardId, labelIds))
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 11. listLabels
        String listLabelsSchema = """
        {
          "type": "object",
          "properties": {}
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("listLabels", "Lista todas as etiquetas disponíveis", listLabelsSchema),
                (exchange, arguments) -> {
                    return Mono.fromCallable(() -> pipefyTools.listLabels())
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 12. searchCards
        String searchCardsSchema = """
        {
          "type": "object",
          "properties": {
            "searchTerm": {"type": "string"}
          },
          "required": ["searchTerm"]
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("searchCards", "Busca cards por termo", searchCardsSchema),
                (exchange, arguments) -> {
                    String searchTerm = (String) arguments.get("searchTerm");
                    return Mono.fromCallable(() -> pipefyTools.searchCards(searchTerm))
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 13. listPhases
        String listPhasesSchema = """
        {
          "type": "object",
          "properties": {}
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("listPhases", "Lista todas as fases do pipeline", listPhasesSchema),
                (exchange, arguments) -> {
                    return Mono.fromCallable(() -> pipefyTools.listPhases())
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 14. listIndustries
        String listIndustriesSchema = """
        {
          "type": "object",
          "properties": {}
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("listIndustries", "Lista opções de indústria", listIndustriesSchema),
                (exchange, arguments) -> {
                    return Mono.fromCallable(() -> pipefyTools.listIndustries())
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 15. listFields
        String listFieldsSchema = """
        {
          "type": "object",
          "properties": {}
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("listFields", "Lista todos os campos disponíveis", listFieldsSchema),
                (exchange, arguments) -> {
                    return Mono.fromCallable(() -> pipefyTools.listFields())
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // 16. createSchedulingLink (Calendly)
        String createSchedulingLinkSchema = """
        {
          "type": "object",
          "properties": {
            "leadName": {"type": "string", "description": "Nome do lead"},
            "leadCompany": {"type": "string", "description": "Empresa do lead"}
          },
          "required": ["leadName", "leadCompany"]
        }
        """;

        tools.add(new McpServerFeatures.AsyncToolSpecification(
                new McpSchema.Tool("createSchedulingLink", "Cria link de agendamento Calendly para o lead escolher horário", createSchedulingLinkSchema),
                (exchange, arguments) -> {
                    String leadName = (String) arguments.get("leadName");
                    String leadCompany = (String) arguments.get("leadCompany");
                    return Mono.fromCallable(() -> calendlyTools.createSchedulingLink(leadName, leadCompany))
                            .map(result -> new McpSchema.CallToolResult(
                                    List.of(new McpSchema.TextContent(result)),
                                    false
                            ));
                }
        ));

        // Retornar lista de tools para ser descoberta pela autoconfiguration
        return tools;
    }
}

