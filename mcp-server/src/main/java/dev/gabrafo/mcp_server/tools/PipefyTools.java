package dev.gabrafo.mcp_server.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.gabrafo.mcp_server.clients.PipefyClient;
import dev.gabrafo.mcp_server.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class PipefyTools {

    private static final Logger log = LoggerFactory.getLogger(PipefyTools.class);

    private final PipefyClient pipefyClient;
    private final ObjectMapper objectMapper;

    public PipefyTools(PipefyClient pipefyClient) {
        this.pipefyClient = pipefyClient;
        this.objectMapper = new ObjectMapper();
    }

    @Tool(
            description = """
                    Cria um novo card no Pipefy.
                    Campos OBRIGATÓRIOS:
                    - title: Título do card
                    - phaseId: ID da fase onde o card será criado
                    - fields: Objeto com os campos do card:
                      * nome_do_contato: Nome do contato (texto curto) - OBRIGATÓRIO
                      * telefone: Telefone (formato de telefone) - OBRIGATÓRIO
                      * email_profissional: Email profissional (formato de email) - OBRIGATÓRIO
                      * empresa: Empresa (texto curto) - OBRIGATÓRIO
                     * ind_stria: Indústria (seleção - use listIndustries para ver opções) - OBRIGATÓRIO
                     * valor_do_neg_cio: Valor do negócio (moeda) - OBRIGATÓRIO
                     * necessidade: Necessidade (texto longo) - OBRIGATÓRIO
                     * interesse_confirmado: Fechamento (checklist vertical) - OPCIONAL (se true envia "Interesse confirmado", se false não envia)
                     * meeting_link: Meeting link (texto curto) - OPCIONAL
                    
                    Fases disponíveis:
                    - 340743010: Prospecção
                    - 340743015: Apresentação
                    - 340743011: Proposta
                    - 340743014: Negociação
                    - 340743016: Follow up
                    - 340743012: Ganho
                    - 340743013: Perdido
                    """
    )
    public String createCard(String title, String phaseId, Map<String, Object> fields) {
        log.info("Tool chamada: createCard | Título: {} | Fase ID: {} | Campos: {}", title, phaseId, fields);
        
        // Converte booleanos para os valores corretos do Pipefy
        if (fields != null && fields.containsKey("interesse_confirmado")) {
            Object interesse = fields.get("interesse_confirmado");
            if (interesse instanceof Boolean) {
                if ((Boolean) interesse) {
                    // Se true, envia "Interesse confirmado" (opção válida do Pipefy)
                    fields.put("interesse_confirmado", "Interesse confirmado");
                    log.info("Campo 'interesse_confirmado' convertido: true -> 'Interesse confirmado'");
                } else {
                    // Se false, remove o campo completamente (campo não obrigatório)
                    fields.remove("interesse_confirmado");
                    log.info("Campo 'interesse_confirmado' removido (valor era false)");
                }
            }
        }
        
        try {
            CreateCardRequest request = new CreateCardRequest(title, null, phaseId, fields);
            PipefyCardDTO card = pipefyClient.createCard(request);
            log.info("Card criado com sucesso: ID={}, Título={}", card.id(), card.title());
            return objectMapper.writeValueAsString(card);
        } catch (Exception e) {
            log.error("Erro ao criar card: título={}, phaseId={}", title, phaseId, e);
            return "Erro ao criar card: " + e.getMessage();
        }
    }

    @Tool(
            description = """
        Lista os campos do formulário inicial para criação de um card em uma fase específica do Pipefy.
        Use esta ferramenta para descobrir os IDs reais dos campos (field_id) antes de criar um card.

        Parâmetros:
        - phaseId: ID da fase do Pipefy cujo formulário inicial deve ser consultado (obrigatório).

        Retorna um JSON contendo os campos do formulário de criação com as seguintes propriedades:
        - id: Identificador interno do campo (use este valor em createCard)
        - label: Nome visível do campo no Pipefy
        - type: Tipo do campo (texto curto, seleção, email, telefone, etc)
        - description: Descrição opcional do campo
        - required: Se o campo é obrigatório (true/false)
    """
    )
    public String listFieldsDynamic(String phaseId) {
        log.info("Tool chamada: listFieldsDynamic | Fase ID: {}", phaseId);
        try {
            // Chama o PipefyClient para retornar apenas os campos do formulário de criação
            List<Map<String, Object>> creationFields = pipefyClient.listCreationFields(phaseId);

            if (creationFields == null || creationFields.isEmpty()) {
                log.warn("Nenhum campo de criação encontrado para a fase {}", phaseId);
                return "Nenhum campo de criação encontrado para a fase especificada (" + phaseId + ").";
            }

            String resultJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(creationFields);
            log.info("Campos de criação listados com sucesso: {} campos encontrados para fase {}", creationFields.size(), phaseId);
            return resultJson;
        } catch (Exception e) {
            log.error("Erro ao listar campos de criação da fase: phaseId={}", phaseId, e);
            return "Erro ao listar campos de criação: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Busca um card específico do Pipefy pelo ID.
                    Retorna todos os detalhes do card incluindo seus campos.
                    """
    )
    public String getCard(String cardId) {
        log.info("Tool chamada: getCard | Card ID: {}", cardId);
        try {
            PipefyCardDTO card = pipefyClient.getCard(cardId);
            log.info("Card recuperado com sucesso: ID={}, Título={}", card.id(), card.title());
            return objectMapper.writeValueAsString(card);
        } catch (Exception e) {
            log.error("Erro ao buscar card: cardId={}", cardId, e);
            return "Erro ao buscar card: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Lista todos os cards de uma fase específica ou de todas as fases do pipe.
                    Parâmetros:
                    - phaseId (opcional): ID da fase para filtrar. Se não informado, retorna cards de todas as fases.
                    
                    Fases disponíveis:
                    - 340743010: Prospecção
                    - 340743015: Apresentação
                    - 340743011: Proposta
                    - 340743014: Negociação
                    - 340743016: Follow up
                    - 340743012: Ganho
                    - 340743013: Perdido
                    """
    )
    public String listCards(String phaseId) {
        log.info("Tool chamada: listCards | Fase ID: {}", phaseId != null ? phaseId : "todas");
        try {
            List<PipefyCardDTO> cards = pipefyClient.listCards(phaseId);
            log.info("Cards listados com sucesso: {} cards encontrados", cards.size());
            return objectMapper.writeValueAsString(cards);
        } catch (Exception e) {
            log.error("Erro ao listar cards: phaseId={}", phaseId, e);
            return "Erro ao listar cards: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Atualiza um card existente no Pipefy.
                    Parâmetros:
                    - cardId: ID do card a ser atualizado (obrigatório)
                    - title: Novo título do card (opcional)
                    - fields: Objeto com os campos a serem atualizados (opcional):
                      * nome_do_contato: Nome do contato - OBRIGATÓRIO se informar fields
                      * telefone: Telefone - OBRIGATÓRIO se informar fields
                      * email_profissional: Email profissional - OBRIGATÓRIO se informar fields
                      * empresa: Empresa - OBRIGATÓRIO se informar fields
                      * ind_stria: Indústria (use listIndustries para ver opções) - OBRIGATÓRIO se informar fields
                      * valor_do_neg_cio: Valor do negócio - OBRIGATÓRIO se informar fields
                      * necessidade: Necessidade - OBRIGATÓRIO se informar fields
                      * interesse_confirmado: Fechamento - OBRIGATÓRIO se informar fields
                      * meeting_link: Meeting link - OPCIONAL
                    """
    )
    public String updateCard(String cardId, String title, Map<String, Object> fields) {
        log.info("Tool chamada: updateCard | Card ID: {} | Novo título: {} | Campos: {}", cardId, title, fields);
        try {
            UpdateCardRequest request = new UpdateCardRequest(cardId, title, fields);
            PipefyCardDTO card = pipefyClient.updateCard(request);
            log.info("Card atualizado com sucesso: ID={}, Título={}", card.id(), card.title());
            return objectMapper.writeValueAsString(card);
        } catch (Exception e) {
            log.error("Erro ao atualizar card: cardId={}", cardId, e);
            return "Erro ao atualizar card: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Move um card para outra fase no Pipefy.
                    Parâmetros:
                    - cardId: ID do card a ser movido (obrigatório)
                    - destinationPhaseId: ID da fase de destino (obrigatório)
                    
                    Fases disponíveis:
                    - 340743010: Prospecção
                    - 340743015: Apresentação
                    - 340743011: Proposta
                    - 340743014: Negociação
                    - 340743016: Follow up
                    - 340743012: Ganho
                    - 340743013: Perdido
                    """
    )
    public String moveCard(String cardId, String destinationPhaseId) {
        log.info("Tool chamada: moveCard | Card ID: {} | Fase destino: {}", cardId, destinationPhaseId);
        try {
            MoveCardRequest request = new MoveCardRequest(cardId, destinationPhaseId);
            PipefyCardDTO card = pipefyClient.moveCard(request);
            log.info("Card movido com sucesso: ID={}, Nova fase: {}", card.id(), destinationPhaseId);
            return objectMapper.writeValueAsString(card);
        } catch (Exception e) {
            log.error("Erro ao mover card: cardId={}, destinationPhaseId={}", cardId, destinationPhaseId, e);
            return "Erro ao mover card: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Deleta um card do Pipefy.
                    ATENÇÃO: Esta ação é irreversível!
                    Parâmetros:
                    - cardId: ID do card a ser deletado (obrigatório)
                    """
    )
    public String deleteCard(String cardId) {
        log.info("Tool chamada: deleteCard | Card ID: {}", cardId);
        try {
            DeleteCardRequest request = new DeleteCardRequest(cardId);
            boolean success = pipefyClient.deleteCard(request);
            if (success) {
                log.info("Card deletado com sucesso: ID={}", cardId);
                return "Card deletado com sucesso: " + cardId;
            } else {
                log.warn("Falha ao deletar card: ID={}", cardId);
                return "Falha ao deletar o card: " + cardId;
            }
        } catch (Exception e) {
            log.error("Erro ao deletar card: cardId={}", cardId, e);
            return "Erro ao deletar card: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Adiciona um comentário em um card do Pipefy.
                    Útil para registrar interações, notas de follow-up, ou detalhes da conversa com o lead.
                    Parâmetros:
                    - cardId: ID do card onde o comentário será adicionado (obrigatório)
                    - text: Texto do comentário (obrigatório)
                    """
    )
    public String createComment(String cardId, String text) {
        log.info("Tool chamada: createComment | Card ID: {} | Texto: {}", cardId, text);
        try {
            String comment = pipefyClient.createComment(cardId, text);
            log.info("Comentário criado com sucesso no card: {}", cardId);
            return comment;
        } catch (Exception e) {
            log.error("Erro ao criar comentário: cardId={}, texto={}", cardId, text, e);
            return "Erro ao criar comentário: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Define uma data de vencimento (due date) para um card.
                    Útil para agendar follow-ups, reuniões ou prazos de proposta.
                    Parâmetros:
                    - cardId: ID do card (obrigatório)
                    - dueDate: Data de vencimento no formato ISO 8601 (YYYY-MM-DD) (obrigatório)
                    
                    Exemplo: "2025-11-15"
                    """
    )
    public String setCardDueDate(String cardId, String dueDate) {
        log.info("Tool chamada: setCardDueDate | Card ID: {} | Due Date: {}", cardId, dueDate);
        try {
            String result = pipefyClient.setCardDueDate(cardId, dueDate);
            log.info("Data de vencimento definida com sucesso para o card: {}", cardId);
            return result;
        } catch (Exception e) {
            log.error("Erro ao definir due date: cardId={}, dueDate={}", cardId, dueDate, e);
            return "Erro ao definir data de vencimento: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Adiciona uma ou mais etiquetas (labels) a um card.
                    Útil para categorizar leads (ex: "Hot Lead", "Follow Up Urgente", "VIP").
                    Parâmetros:
                    - cardId: ID do card (obrigatório)
                    - labelIds: Lista de IDs das etiquetas a serem adicionadas (obrigatório)
                    
                    Use listLabels para ver as etiquetas disponíveis no pipe.
                    """
    )
    public String addLabelsToCard(String cardId, List<String> labelIds) {
        log.info("Tool chamada: addLabelsToCard | Card ID: {} | Label IDs: {}", cardId, labelIds);
        try {
            String result = pipefyClient.addLabelsToCard(cardId, labelIds);
            log.info("Etiquetas adicionadas com sucesso ao card: {}", cardId);
            return result;
        } catch (Exception e) {
            log.error("Erro ao adicionar etiquetas: cardId={}, labelIds={}", cardId, labelIds, e);
            return "Erro ao adicionar etiquetas: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Lista todas as etiquetas (labels) disponíveis no pipe.
                    Retorna o ID e nome de cada etiqueta para uso com addLabelsToCard.
                    """
    )
    public String listLabels() {
        log.info("Tool chamada: listLabels");
        try {
            List<Map<String, Object>> labels = pipefyClient.listLabels();
            log.info("Etiquetas listadas com sucesso: {} etiquetas encontradas", labels.size());
            return objectMapper.writeValueAsString(labels);
        } catch (Exception e) {
            log.error("Erro ao listar etiquetas", e);
            return "Erro ao listar etiquetas: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Busca cards no Pipefy por texto (título, campos, etc).
                    Útil para encontrar leads rapidamente sem saber o ID exato.
                    Parâmetros:
                    - searchTerm: Termo de busca (nome do lead, empresa, email, etc) (obrigatório)
                    """
    )
    public String searchCards(String searchTerm) {
        log.info("Tool chamada: searchCards | Termo de busca: {}", searchTerm);
        try {
            List<PipefyCardDTO> cards = pipefyClient.searchCards(searchTerm);
            log.info("Busca realizada com sucesso: {} cards encontrados", cards.size());
            return objectMapper.writeValueAsString(cards);
        } catch (Exception e) {
            log.error("Erro ao buscar cards: searchTerm={}", searchTerm, e);
            return "Erro ao buscar cards: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Lista todas as fases (phases) do pipeline de vendas.
                    Retorna o ID e nome de cada fase para uso com createCard e moveCard.
                    
                    Fases típicas:
                    - Prospecção: primeiro contato
                    - Apresentação: demonstração do produto/serviço
                    - Proposta: envio de proposta comercial
                    - Negociação: discussão de termos
                    - Follow up: acompanhamento
                    - Ganho: venda fechada
                    - Perdido: oportunidade perdida
                    """
    )
    public String listPhases() {
        log.info("Tool chamada: listPhases");
        try {
            List<Map<String, Object>> phases = pipefyClient.listPhases();
            log.info("Fases listadas com sucesso: {} fases encontradas", phases.size());
            return objectMapper.writeValueAsString(phases);
        } catch (Exception e) {
            log.error("Erro ao listar fases", e);
            return "Erro ao listar fases: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Lista todas as opções de indústria disponíveis para o campo "ind_stria".
                    Retorna as opções válidas para usar ao criar ou atualizar cards.
                    """
    )
    public String listIndustries() {
        log.info("Tool chamada: listIndustries");
        try {
            List<String> industries = pipefyClient.listIndustries();
            log.info("Indústrias listadas com sucesso: {} opções", industries.size());
            return objectMapper.writeValueAsString(industries);
        } catch (Exception e) {
            log.error("Erro ao listar indústrias", e);
            return "Erro ao listar indústrias: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Lista todos os campos disponíveis para criação de cards.
                    Retorna informações sobre cada campo (ID, nome, tipo, se é obrigatório).
                    Útil para entender quais dados são necessários ao criar um card.
                    """
    )
    public String listFields() {
        log.info("Tool chamada: listFields");
        try {
            List<Map<String, Object>> fields = pipefyClient.listAllFields();
            log.info("Campos listados com sucesso: {} campos encontrados", fields.size());
            return objectMapper.writeValueAsString(fields);
        } catch (Exception e) {
            log.error("Erro ao listar campos", e);
            return "Erro ao listar campos: " + e.getMessage();
        }
    }
}

