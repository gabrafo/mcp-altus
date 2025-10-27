package dev.gabrafo.mcp_server.clients;

import dev.gabrafo.mcp_server.dto.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.client.HttpGraphQlClient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class PipefyClient {

    private final HttpGraphQlClient graphQlClient;
    private final String pipeId;

    public PipefyClient(HttpGraphQlClient graphQlClient,
                        @Value("${pipefy.pipe.id}") String pipeId) {
        this.graphQlClient = graphQlClient;
        this.pipeId = pipeId;
    }

    public PipefyCardDTO createCard(CreateCardRequest request) {
        Objects.requireNonNull(request.title(), "title é obrigatório");
        Objects.requireNonNull(request.phaseId(), "phaseId é obrigatório");
        Objects.requireNonNull(request.fields(), "fields é obrigatório");
        validateRequiredFields(request.fields());

        String mutation = """
                mutation CreateCard($input: CreateCardInput!) {
                  createCard(input: $input) {
                    card {
                      id
                      title
                      pipe { id }
                      current_phase { id name }
                      created_at
                      updated_at
                      fields {
                        name
                        value
                        field { id }
                      }
                    }
                  }
                }
                """;

        Map<String, Object> input = new HashMap<>();
        input.put("title", request.title());
        input.put("pipe_id", pipeId);
        input.put("phase_id", request.phaseId());
        input.put("fields_attributes", toFieldInputs(request.fields()));

        Map<String, Object> cardData = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("createCard.card")
                .toEntity(Map.class)
                .block();

        return toCardDTO(cardData);
    }

    public PipefyCardDTO getCard(String cardId) {
        Objects.requireNonNull(cardId, "cardId é obrigatório");

        String query = """
                query GetCard($id: ID!) {
                  card(id: $id) {
                    id
                    title
                    pipe { id }
                    current_phase { id name }
                    created_at
                    updated_at
                    fields {
                      name
                      value
                      field { id }
                    }
                  }
                }
                """;

        Map<String, Object> cardData = graphQlClient.document(query)
                .variable("id", cardId)
                .retrieve("card")
                .toEntity(Map.class)
                .block();

        return toCardDTO(cardData);
    }

    public List<Map<String, Object>> listFields(String phaseId) {
        String query = """
            query PhaseFields($phaseId: ID!) {
              phase(id: $phaseId) {
                id
                name
                fields {
                  id
                  label
                  type
                  description
                  required
                }
              }
            }
            """;

        Map<String, Object> phase = graphQlClient.document(query)
                .variable("phaseId", phaseId)
                .retrieve("phase")
                .toEntity(Map.class)
                .block();

        if (phase == null || phase.get("fields") == null) {
            return List.of();
        }

        return (List<Map<String, Object>>) phase.get("fields");
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listCreationFields(String phaseId) {
        Objects.requireNonNull(phaseId, "phaseId é obrigatório");

        String query = """
        query PhaseCreationFields($phaseId: ID!) {
          phase(id: $phaseId) {
            id
            name
            fields {
              id
              label
              type
              description
              required
            }
          }
        }
        """;

        Map<String, Object> phase = graphQlClient.document(query)
                .variable("phaseId", phaseId)
                .retrieve("phase")
                .toEntity(Map.class)
                .block();

        if (phase == null || phase.get("fields") == null) {
            return List.of();
        }

        // Filtra apenas os campos do formulário de criação, caso você queira algum critério específico
        List<Map<String, Object>> fields = (List<Map<String, Object>>) phase.get("fields");

        return fields.stream()
                .map(f -> {
                    Map<String, Object> fieldMap = new HashMap<>();
                    fieldMap.put("id", f.get("id"));
                    fieldMap.put("label", f.get("label"));
                    fieldMap.put("type", f.get("type"));
                    fieldMap.put("description", f.get("description"));
                    fieldMap.put("required", f.get("required"));
                    return fieldMap;
                })
                .collect(Collectors.toList());
    }

    public List<PipefyCardDTO> listCards(String phaseId) {
        String query;
        String path;
        Map<String, Object> variables = new HashMap<>();

        if (phaseId != null && !phaseId.isBlank()) {
            query = """
                    query CardsByPhase($phaseId: ID!) {
                      phase(id: $phaseId) {
                        cards {
                          edges {
                            node {
                              id
                              title
                              pipe { id }
                              current_phase { id name }
                              created_at
                              updated_at
                              fields {
                                name
                                value
                                field { id }
                              }
                            }
                          }
                        }
                      }
                    }
                    """;
            variables.put("phaseId", phaseId);
            path = "phase.cards.edges";
        } else {
            query = """
                    query CardsByPipe($pipeId: ID!) {
                      pipe(id: $pipeId) {
                        cards {
                          edges {
                            node {
                              id
                              title
                              pipe { id }
                              current_phase { id name }
                              created_at
                              updated_at
                              fields {
                                name
                                value
                                field { id }
                              }
                            }
                          }
                        }
                      }
                    }
                    """;
            variables.put("pipeId", pipeId);
            path = "pipe.cards.edges";
        }

        List<Map> edges = graphQlClient.document(query)
                .variables(variables)
                .retrieve(path)
                .toEntityList(Map.class)
                .block();

        if (edges == null) return List.of();

        return edges.stream()
                .map(edge -> (Map<String, Object>) edge.get("node"))
                .filter(Objects::nonNull)
                .map(this::toCardDTO)
                .collect(Collectors.toList());
    }

    public PipefyCardDTO updateCard(UpdateCardRequest request) {
        Objects.requireNonNull(request.cardId(), "cardId é obrigatório");

        String mutation = """
                mutation UpdateCard($input: UpdateCardInput!) {
                  updateCard(input: $input) {
                    card {
                      id
                      title
                      pipe { id }
                      current_phase { id name }
                      created_at
                      updated_at
                      fields {
                        name
                        value
                        field { id }
                      }
                    }
                  }
                }
                """;

        Map<String, Object> input = new HashMap<>();
        input.put("id", request.cardId());
        if (request.title() != null) input.put("title", request.title());
        if (request.fields() != null && !request.fields().isEmpty()) {
            input.put("fields_attributes", toFieldInputs(request.fields()));
        }

        Map<String, Object> cardData = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("updateCard.card")
                .toEntity(Map.class)
                .block();

        return toCardDTO(cardData);
    }

    public PipefyCardDTO moveCard(MoveCardRequest request) {
        Objects.requireNonNull(request.cardId(), "cardId é obrigatório");
        Objects.requireNonNull(request.destinationPhaseId(), "destinationPhaseId é obrigatório");

        String mutation = """
                mutation MoveCard($input: MoveCardToPhaseInput!) {
                  moveCardToPhase(input: $input) {
                    card {
                      id
                      title
                      pipe { id }
                      current_phase { id name }
                      created_at
                      updated_at
                      fields {
                        name
                        value
                        field { id }
                      }
                    }
                  }
                }
                """;

        Map<String, Object> input = new HashMap<>();
        input.put("card_id", request.cardId());
        input.put("destination_phase_id", request.destinationPhaseId());

        Map<String, Object> cardData = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("moveCardToPhase.card")
                .toEntity(Map.class)
                .block();

        return toCardDTO(cardData);
    }

    public boolean deleteCard(DeleteCardRequest request) {
        Objects.requireNonNull(request.cardId(), "cardId é obrigatório");

        String mutation = """
                mutation DeleteCard($input: DeleteCardInput!) {
                  deleteCard(input: $input) {
                    success
                  }
                }
                """;

        Map<String, Object> input = Map.of("id", request.cardId());

        Map<String, Object> result = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("deleteCard")
                .toEntity(Map.class)
                .block();

        if (result == null) return false;
        Object success = result.get("success");
        return Boolean.TRUE.equals(success) || (success instanceof String s && Boolean.parseBoolean(s));
    }

    private void validateRequiredFields(Map<String, Object> fields) {
        List<String> required = List.of(
                "nome_do_contato",
                "telefone",
                "email_profissional",
                "empresa",
                "ind_stria",
                "valor_do_neg_cio",
                "necessidade"
        );
        for (String key : required) {
            if (!fields.containsKey(key) || fields.get(key) == null || fields.get(key).toString().isBlank()) {
                throw new IllegalArgumentException("Campo obrigatório ausente: " + key);
            }
        }
    }

    private List<Map<String, Object>> toFieldInputs(Map<String, Object> fields) {
        return fields.entrySet().stream()
                .map(e -> Map.of(
                        "field_id", e.getKey(),
                        "field_value", e.getValue()
                ))
                .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private PipefyCardDTO toCardDTO(Map<String, Object> card) {
        if (card == null) return null;

        String id = String.valueOf(card.get("id"));
        String title = Objects.toString(card.get("title"), null);
        // pipe id
        String pId = extractNestedId(card.get("pipe"));
        // phase id => current_phase
        String phId = extractNestedId(card.get("current_phase"));
        String createdAt = Objects.toString(card.get("created_at"), null);
        String updatedAt = Objects.toString(card.get("updated_at"), null);

        List<Map<String, Object>> fields = (List<Map<String, Object>>) card.getOrDefault("fields", List.of());
        List<PipefyFieldDTO> fieldDTOs = fields.stream().map(f -> {
            String name = Objects.toString(f.get("name"), null);
            String value = Objects.toString(f.get("value"), null);
            String fieldId = null;
            Object fieldObj = f.get("field");
            if (fieldObj instanceof Map<?, ?> m) {
                Object idObj = m.get("id");
                fieldId = idObj != null ? idObj.toString() : null;
            }
            return new PipefyFieldDTO(name, value, fieldId);
        }).collect(Collectors.toList());

        return new PipefyCardDTO(id, title, pId, phId, createdAt, updatedAt, fieldDTOs);
    }

    private String extractNestedId(Object nested) {
        if (nested instanceof Map<?, ?> m) {
            Object id = m.get("id");
            return id != null ? id.toString() : null;
        }
        return null;
    }

    /**
     * Cria um comentário em um card
     */
    public String createComment(String cardId, String text) {
        Objects.requireNonNull(cardId, "cardId é obrigatório");
        Objects.requireNonNull(text, "text é obrigatório");

        String mutation = """
                mutation CreateComment($input: CreateCommentInput!) {
                  createComment(input: $input) {
                    comment {
                      id
                      text
                      created_at
                    }
                  }
                }
                """;

        Map<String, Object> input = Map.of(
                "card_id", cardId,
                "text", text
        );

        Map<String, Object> result = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("createComment.comment")
                .toEntity(Map.class)
                .block();

        return result != null ? "Comentário adicionado com sucesso: " + result.get("text") : "Erro ao adicionar comentário";
    }

    /**
     * Define uma data de vencimento para um card
     */
    public String setCardDueDate(String cardId, String dueDate) {
        Objects.requireNonNull(cardId, "cardId é obrigatório");
        Objects.requireNonNull(dueDate, "dueDate é obrigatório");

        String mutation = """
                mutation SetDueDate($input: SetCardDueDateInput!) {
                  setCardDueDate(input: $input) {
                    card {
                      id
                      title
                      due_date
                    }
                  }
                }
                """;

        Map<String, Object> input = Map.of(
                "card_id", cardId,
                "due_date", dueDate
        );

        Map<String, Object> result = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("setCardDueDate.card")
                .toEntity(Map.class)
                .block();

        return result != null ? "Data de vencimento definida para: " + dueDate : "Erro ao definir data de vencimento";
    }

    /**
     * Adiciona etiquetas (labels) a um card
     */
    public String addLabelsToCard(String cardId, List<String> labelIds) {
        Objects.requireNonNull(cardId, "cardId é obrigatório");
        Objects.requireNonNull(labelIds, "labelIds é obrigatório");

        String mutation = """
                mutation SetLabels($input: SetCardLabelsInput!) {
                  setCardLabels(input: $input) {
                    card {
                      id
                      title
                      labels {
                        id
                        name
                      }
                    }
                  }
                }
                """;

        Map<String, Object> input = Map.of(
                "card_id", cardId,
                "label_ids", labelIds
        );

        Map<String, Object> result = graphQlClient.document(mutation)
                .variable("input", input)
                .retrieve("setCardLabels.card")
                .toEntity(Map.class)
                .block();

        return result != null ? "Etiquetas adicionadas com sucesso" : "Erro ao adicionar etiquetas";
    }

    /**
     * Lista todas as etiquetas disponíveis no pipe
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listLabels() {
        String query = """
                query ListLabels($pipeId: ID!) {
                  pipe(id: $pipeId) {
                    labels {
                      id
                      name
                      color
                    }
                  }
                }
                """;

        Map<String, Object> pipe = graphQlClient.document(query)
                .variable("pipeId", pipeId)
                .retrieve("pipe")
                .toEntity(Map.class)
                .block();

        if (pipe == null || pipe.get("labels") == null) {
            return List.of();
        }

        return (List<Map<String, Object>>) pipe.get("labels");
    }

    /**
     * Busca cards por termo de busca
     */
    @SuppressWarnings("unchecked")
    public List<PipefyCardDTO> searchCards(String searchTerm) {
        Objects.requireNonNull(searchTerm, "searchTerm é obrigatório");

        String query = """
                query SearchCards($pipeId: ID!, $search: String!) {
                  pipe(id: $pipeId) {
                    cards(search: $search) {
                      edges {
                        node {
                          id
                          title
                          pipe { id }
                          current_phase { id name }
                          created_at
                          updated_at
                          fields {
                            name
                            value
                            field { id }
                          }
                        }
                      }
                    }
                  }
                }
                """;

        List<Map> edges = graphQlClient.document(query)
                .variable("pipeId", pipeId)
                .variable("search", searchTerm)
                .retrieve("pipe.cards.edges")
                .toEntityList(Map.class)
                .block();

        if (edges == null) return List.of();

        return edges.stream()
                .map(edge -> (Map<String, Object>) edge.get("node"))
                .filter(Objects::nonNull)
                .map(this::toCardDTO)
                .collect(Collectors.toList());
    }

    /**
     * Lista todas as fases do pipeline
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listPhases() {
        String query = """
                query ListPhases($pipeId: ID!) {
                  pipe(id: $pipeId) {
                    phases {
                      id
                      name
                      description
                    }
                  }
                }
                """;

        Map<String, Object> pipe = graphQlClient.document(query)
                .variable("pipeId", pipeId)
                .retrieve("pipe")
                .toEntity(Map.class)
                .block();

        if (pipe == null || pipe.get("phases") == null) {
            return List.of();
        }

        return (List<Map<String, Object>>) pipe.get("phases");
    }

    /**
     * Lista todas as opções de indústria consultando o Pipefy
     */
    @SuppressWarnings("unchecked")
    public List<String> listIndustries() {
        String query = """
                query GetFieldOptions($pipeId: ID!) {
                  pipe(id: $pipeId) {
                    start_form_fields {
                      id
                      label
                      options
                    }
                  }
                }
                """;

        Map<String, Object> pipe = graphQlClient.document(query)
                .variable("pipeId", pipeId)
                .retrieve("pipe")
                .toEntity(Map.class)
                .block();

        if (pipe == null || pipe.get("start_form_fields") == null) {
            return List.of();
        }

        List<Map<String, Object>> fields = (List<Map<String, Object>>) pipe.get("start_form_fields");
        
        // Busca o campo "Indústria" e retorna suas opções
        for (Map<String, Object> field : fields) {
            String label = Objects.toString(field.get("label"), "");
            if (label.equalsIgnoreCase("Indústria") || label.equalsIgnoreCase("Industria")) {
                List<String> options = (List<String>) field.get("options");
                return options != null ? new ArrayList<>(options) : List.of();
            }
        }
        
        return List.of();
    }

    /**
     * Lista todos os campos disponíveis para criação de cards
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listAllFields() {
        String query = """
                query AllFields($pipeId: ID!) {
                  pipe(id: $pipeId) {
                    start_form_fields {
                      id
                      label
                      type
                      description
                      required
                    }
                  }
                }
                """;

        Map<String, Object> pipe = graphQlClient.document(query)
                .variable("pipeId", pipeId)
                .retrieve("pipe")
                .toEntity(Map.class)
                .block();

        if (pipe == null || pipe.get("start_form_fields") == null) {
            return List.of();
        }

        return (List<Map<String, Object>>) pipe.get("start_form_fields");
    }

}
