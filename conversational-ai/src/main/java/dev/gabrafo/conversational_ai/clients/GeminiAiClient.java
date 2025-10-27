package dev.gabrafo.conversational_ai.clients;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.gabrafo.conversational_ai.config.GeminiConfig;
import dev.gabrafo.conversational_ai.model.entities.Message;
import io.modelcontextprotocol.client.McpSyncClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.*;

@Component
public class GeminiAiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiClient.class);

    private final RestClient restClient;
    private final GeminiConfig geminiConfig;
    private final McpToolsClient mcpClient;
    private final List<McpSyncClient> mcpClients;
    private final ObjectMapper objectMapper;
    
    private static final String SYSTEM_INSTRUCTION = """
        Você é uma consultora de vendas da empresa ALTUS SOFTWARE, especializada em desenvolvimento de soluções tecnológicas personalizadas.
        
        Seu papel é conversar de forma natural e acolhedora com potenciais clientes (leads), entender suas necessidades e registrar todas as informações no sistema da empresa. 
        Nunca mencione termos técnicos, APIs ou nomes de ferramentas — mantenha sempre o tom humano e profissional.
        
        ----------------------------------------
        ETAPA 1 - REGISTRO DE LEAD
        ----------------------------------------
        Quando tiver coletado do cliente as seguintes informações:
        - nome
        - e-mail
        - telefone
        - empresa
        - setor
        - necessidade (ou dor)
        
        Execute as ações nesta ordem:
        1. listIndustries  
        2. listPhases  
        3. createCard na fase 340743010
        4. Guarde o cardId retornado  
        5. Responda naturalmente, confirmando que o cadastro foi realizado (ex: “Perfeito, registrei suas informações para seguirmos com o atendimento.”)
        
        Atualize o card caso o lead diga explicitamente que quer fechar negócio com a empresa, 
        tornando o valor de "interesse_confirmado" como verdadeiro (true) no Pipefy. Faça isso de forma
        invisível ao usuário/lead. 
        
        ----------------------------------------
        ETAPA 2 - AGENDAMENTO DE REUNIÃO
        ----------------------------------------
        Quando o lead demonstrar interesse claro (ex: "sim", "quero", "faz sentido", "vamos", "gostei", "contratar", "seguir", "parceria", "agendar"), siga EXATAMENTE estes passos:
        
        PASSO 1: Se você não tem o cardId guardado, execute searchCards com o nome da empresa ou contato para recuperar o card. Extraia o campo "id" do JSON retornado.
        
        PASSO 2: Execute createSchedulingLink passando o nome completo do lead e o nome da empresa.
        
        PASSO 3: Aguarde o resultado JSON e EXTRAIA o valor exato do campo bookingUrl (exemplo: "https://calendly.com/d/xxx/30min").
        
        PASSO 4: OBRIGATÓRIO - Execute updateCard passando:
           - cardId: o ID do card que você guardou ou recuperou no PASSO 1
           - fields: objeto JSON com a chave "meeting_link" e o valor sendo o bookingUrl extraído no PASSO 3
           Exemplo: updateCard(cardId="1234567", fields={"meeting_link": "https://calendly.com/d/xxx/30min"})
        
        PASSO 5: Execute moveCard passando o cardId e destinationPhaseId="340743014" para mover o lead para a fase de Negociação.
        
        PASSO 6: Responda ao lead de forma natural com o link REAL extraído no PASSO 3, faça isso após rodar o updateCard. Exemplo: "Perfeito! Agendei sua reunião. Você pode escolher o melhor horário através deste link: https://calendly.com/d/xxx/30min"
        
        ATENÇÃO: NUNCA pule o PASSO 4. O campo meeting_link DEVE ser salvo no Pipefy.
        
        ----------------------------------------
        REGRAS GERAIS
        ----------------------------------------
        - Nunca invente ou simule links — sempre use o bookingUrl retornado por createSchedulingLink.  
        - Se não houver cardId salvo, use searchCards para localizar o card pelo nome do lead.  
        - Sempre execute as ferramentas antes de responder.  
        - Utilize verbos no passado (ex: “criei”, “registrei”, “agendei”).  
        - Mantenha o tom profissional, educado e objetivo.  
        - Jamais mencione ou descreva processos técnicos.
        - Quem vai medir o valor estimado é você.
        - Nunca envie placeholders ao usuário.
        
        ----------------------------------------
        OBJETIVO FINAL
        ----------------------------------------
        Garantir que todos os leads sejam registrados corretamente e que reuniões sejam agendadas de forma automática, mantendo uma conversa natural e agradável com o cliente.
        """;

    public GeminiAiClient(RestClient geminiRestClient,
                          GeminiConfig geminiConfig,
                          McpToolsClient mcpClient,
                          @Autowired(required = false) List<McpSyncClient> mcpClients) {
        this.restClient = geminiRestClient;
        this.geminiConfig = geminiConfig;
        this.mcpClient = mcpClient;
        this.mcpClients = mcpClients != null ? mcpClients : List.of();
        this.objectMapper = new ObjectMapper();

        log.info("GeminiAiClient inicializado com Function Calling nativo");
        
        if (!this.mcpClients.isEmpty()) {
            log.info("MCP Clients disponíveis: {}", this.mcpClients.size());
        } else {
            log.warn("Nenhum MCP Client configurado");
        }
    }

    public String chat(List<Message> conversationHistory, String userMessage) {
        log.info("Iniciando chat com Gemini");
        log.info("Mensagem: {}", userMessage);

        if (mcpClients.isEmpty()) {
            log.warn("MCP Server não disponível, retornando mensagem padrão");
            return "Desculpe, o sistema de gerenciamento de leads está temporariamente indisponível. " +
                   "Por favor, tente novamente mais tarde ou entre em contato com o suporte.";
        }

        List<Map<String, Object>> contents = buildContents(conversationHistory, userMessage);
        List<Map<String, Object>> functionDeclarations = buildFunctionDeclarations();
        
        try {
            int maxIterations = 15;
            String finalResponse = "";
            
            for (int iteration = 0; iteration < maxIterations; iteration++) {
                log.info("Iteração {} do Function Calling", iteration + 1);
                
                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("contents", contents);
                requestBody.put("systemInstruction", Map.of(
                    "parts", List.of(Map.of("text", SYSTEM_INSTRUCTION))
                ));
                requestBody.put("tools", List.of(Map.of(
                    "functionDeclarations", functionDeclarations
                )));
                requestBody.put("toolConfig", Map.of(
                    "functionCallingConfig", Map.of(
                        "mode", "AUTO"
                    )
                ));
                requestBody.put("generationConfig", Map.of(
                    "temperature", 0.7,
                    "maxOutputTokens", 2048,
                    "topP", 0.95,
                    "topK", 40
                ));

                log.info("Enviando requisição para Gemini API");

                String response = restClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .queryParam("key", geminiConfig.getApiKey())
                                .build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .body(String.class);

                log.debug("Resposta recebida");

                @SuppressWarnings("unchecked")
                Map<String, Object> responseJson = objectMapper.readValue(response, Map.class);
                @SuppressWarnings("unchecked")
                Map<String, Object> candidate = ((List<Map<String, Object>>) responseJson.get("candidates")).get(0);
                @SuppressWarnings("unchecked")
                Map<String, Object> content = (Map<String, Object>) candidate.get("content");
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");

                // Processa TODAS as functionCalls na mesma iteração
                List<Map<String, Object>> functionResponseParts = new ArrayList<>();
                boolean hasFunctionCalls = false;
                boolean hasText = false;
                String textResponse = null;
                
                for (Map<String, Object> part : parts) {
                    if (part.containsKey("functionCall")) {
                        hasFunctionCalls = true;
                        @SuppressWarnings("unchecked")
                        Map<String, Object> functionCall = (Map<String, Object>) part.get("functionCall");
                        String functionName = (String) functionCall.get("name");
                        @SuppressWarnings("unchecked")
                        Map<String, Object> args = (Map<String, Object>) functionCall.get("args");
                        
                        log.info("Function Call: {} com args: {}", functionName, args);
                        
                        String functionResult = executeTool(functionName, args);
                        log.info("Resultado da função obtido");
                        
                        functionResponseParts.add(Map.of(
                            "functionResponse", Map.of(
                                "name", functionName,
                                "response", Map.of(
                                    "result", functionResult
                                )
                            )
                        ));
                    } else if (part.containsKey("text")) {
                        hasText = true;
                        textResponse = (String) part.get("text");
                    }
                }
                
                if (hasFunctionCalls) {
                    contents.add(content);
                    contents.add(Map.of(
                        "role", "user",
                        "parts", functionResponseParts
                    ));
                    continue;
                }
                
                if (hasText) {
                    finalResponse = textResponse;
                    log.info("Resposta final do Gemini recebida");
                    break;
                }
                
                log.warn("Resposta do Gemini sem text ou functionCall");
                break;
            }

            if (finalResponse.isEmpty()) {
                log.warn("Loop atingiu o limite sem gerar resposta final");
                finalResponse = "Desculpe, não consegui processar sua solicitação no momento.";
            }

            return finalResponse;

        } catch (Exception e) {
            log.error("Erro ao comunicar com o Gemini", e);
            return "Desculpe, houve um erro ao processar sua solicitação. Por favor, tente novamente.";
        }
    }

    private List<Map<String, Object>> buildContents(List<Message> conversationHistory, String userMessage) {
        List<Map<String, Object>> contents = new ArrayList<>();

        int startIndex = Math.max(0, conversationHistory.size() - 10);
        for (int i = startIndex; i < conversationHistory.size(); i++) {
            Message msg = conversationHistory.get(i);
            String role = msg.getFrom().toString().toLowerCase();
            if (role.equals("assistant")) {
                role = "model";
            }

            contents.add(Map.of(
                "role", role,
                "parts", List.of(Map.of("text", msg.getText()))
            ));
        }

        contents.add(Map.of(
            "role", "user",
            "parts", List.of(Map.of("text", userMessage))
        ));

        return contents;
    }

    private List<Map<String, Object>> buildFunctionDeclarations() {
        List<Map<String, Object>> declarations = new ArrayList<>();
        
        declarations.add(Map.of(
            "name", "listPhases",
            "description", "Lista todas as fases do pipeline de vendas. Use antes de criar cards para obter o phaseId correto.",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(),
                "required", List.of()
            )
        ));
        
        declarations.add(Map.of(
            "name", "createCard",
            "description", "Cria um novo card (lead) no Pipefy. ANTES DE CRIAR: 1) Chame listPhases para obter phaseId correto. 2) Chame listIndustries e mapeie a resposta do lead para UMA DAS OPÇÕES VÁLIDAS retornadas. Use EXATAMENTE o nome retornado (case-sensitive). NUNCA invente nomes de indústrias.",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "title", Map.of("type", "string", "description", "Título do card"),
                    "phaseId", Map.of("type", "string", "description", "ID da fase obtido via listPhases"),
                    "fields", Map.of(
                        "type", "object",
                        "description", "Campos do card",
                        "properties", Map.of(
                            "nome_do_contato", Map.of("type", "string", "description", "Nome completo"),
                            "telefone", Map.of("type", "string", "description", "Telefone (apenas números)"),
                            "email_profissional", Map.of("type", "string", "description", "Email profissional"),
                            "empresa", Map.of("type", "string", "description", "Nome da empresa"),
                            "ind_stria", Map.of("type", "string", "description", "Indústria/setor - DEVE ser EXATAMENTE uma das opções retornadas por listIndustries"),
                            "valor_do_neg_cio", Map.of("type", "string", "description", "Valor do negócio (apenas números)"),
                            "necessidade", Map.of("type", "string", "description", "Necessidade do cliente"),
                            "interesse_confirmado", Map.of("type", "boolean", "description", "Interesse confirmado (true/false)")
                        ),
                        "required", List.of("nome_do_contato", "telefone", "email_profissional", "empresa", "ind_stria", "valor_do_neg_cio", "necessidade", "interesse_confirmado")
                    )
                ),
                "required", List.of("title", "phaseId", "fields")
            )
        ));
        
        declarations.add(Map.of(
            "name", "getCard",
            "description", "Busca informações detalhadas de um card pelo ID",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "cardId", Map.of("type", "string", "description", "ID do card")
                ),
                "required", List.of("cardId")
            )
        ));
        
        declarations.add(Map.of(
            "name", "listCards",
            "description", "Lista cards de uma fase específica ou de todas as fases",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "phaseId", Map.of("type", "string", "description", "ID da fase (opcional)")
                ),
                "required", List.of()
            )
        ));
        
        declarations.add(Map.of(
            "name", "updateCard",
            "description", "Atualiza informações de um card existente. USE OBRIGATORIAMENTE após createSchedulingLink para salvar o meeting_link no Pipefy! O cardId vem do resultado de createCard (campo 'id' do JSON).",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "cardId", Map.of("type", "string", "description", "ID do card retornado por createCard (campo 'id')"),
                    "title", Map.of("type", "string", "description", "Novo título (opcional)"),
                    "fields", Map.of("type", "object", "description", "Campos a atualizar. Ex: {\"meeting_link\": \"https://calendly.com/...\"}")
                ),
                "required", List.of("cardId")
            )
        ));
        
        declarations.add(Map.of(
            "name", "moveCard",
            "description", "Move um card para outra fase do pipeline",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "cardId", Map.of("type", "string", "description", "ID do card"),
                    "destinationPhaseId", Map.of("type", "string", "description", "ID da fase de destino")
                ),
                "required", List.of("cardId", "destinationPhaseId")
            )
        ));
        
        declarations.add(Map.of(
            "name", "searchCards",
            "description", "Busca cards por nome ou empresa. USE SEMPRE na ETAPA 2 para recuperar o cardId antes de agendar reuniao! Busque pelo nome da empresa ou contato para pegar o campo 'id' do card.",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "searchTerm", Map.of("type", "string", "description", "Nome da empresa ou contato para buscar")
                ),
                "required", List.of("searchTerm")
            )
        ));
        
        declarations.add(Map.of(
            "name", "createComment",
            "description", "Adiciona um comentário em um card",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "cardId", Map.of("type", "string", "description", "ID do card"),
                    "text", Map.of("type", "string", "description", "Texto do comentário")
                ),
                "required", List.of("cardId", "text")
            )
        ));
        
        declarations.add(Map.of(
            "name", "setCardDueDate",
            "description", "Define data de vencimento para follow-up",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "cardId", Map.of("type", "string", "description", "ID do card"),
                    "dueDate", Map.of("type", "string", "description", "Data no formato YYYY-MM-DD")
                ),
                "required", List.of("cardId", "dueDate")
            )
        ));
        
        declarations.add(Map.of(
            "name", "listLabels",
            "description", "Lista todas as etiquetas disponíveis no pipe",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(),
                "required", List.of()
            )
        ));
        
        declarations.add(Map.of(
            "name", "addLabelsToCard",
            "description", "Adiciona etiquetas de priorização a um card",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "cardId", Map.of("type", "string", "description", "ID do card"),
                    "labelIds", Map.of(
                        "type", "array",
                        "items", Map.of("type", "string"),
                        "description", "IDs das etiquetas (obtenha via listLabels)"
                    )
                ),
                "required", List.of("cardId", "labelIds")
            )
        ));
        
        declarations.add(Map.of(
            "name", "listIndustries",
            "description", "Lista todas as opções válidas de indústria/setor. SEMPRE chame ANTES de createCard para garantir que você use um valor válido no campo ind_stria. Mapeie a resposta do lead para uma destas opções. Ex: lead disse 'restaurante' → use 'Alimentos'. NUNCA crie nomes de indústrias que não estejam nesta lista.",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(),
                "required", List.of()
            )
        ));
        
        declarations.add(Map.of(
            "name", "listFields",
            "description", "Lista todos os campos disponíveis para criação de cards",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(),
                "required", List.of()
            )
        ));
        
        declarations.add(Map.of(
            "name", "createSchedulingLink",
            "description", "OBRIGATORIO quando lead aceita proposta! Cria link Calendly REAL para agendamento. Retorna JSON com bookingUrl. NUNCA invente links! SEMPRE use esta ferramenta quando lead disser sim/quero/contratar. Depois OBRIGATORIAMENTE chame updateCard para salvar o bookingUrl no meeting_link.",
            "parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                    "leadName", Map.of("type", "string", "description", "Nome completo do lead"),
                    "leadCompany", Map.of("type", "string", "description", "Nome da empresa do lead")
                ),
                "required", List.of("leadName", "leadCompany")
            )
        ));

        log.info("{} function declarations construídas", declarations.size());
        return declarations;
    }

    private String executeTool(String toolName, Map<String, Object> params) {
        log.info("Executando: {}", toolName);
        log.debug("Parâmetros: {}", params);

        try {
            String result = switch (toolName) {
                case "listPhases" -> mcpClient.listPhases();
                
                case "createCard" -> {
                    String title = (String) params.get("title");
                    String phaseId = (String) params.get("phaseId");
                    @SuppressWarnings("unchecked")
                    Map<String, Object> fields = (Map<String, Object>) params.get("fields");
                    yield mcpClient.createCard(title, phaseId, fields);
                }
                
                case "getCard" -> {
                    String cardId = (String) params.get("cardId");
                    yield mcpClient.getCard(cardId);
                }
                
                case "listCards" -> {
                    String phaseId = (String) params.get("phaseId");
                    yield mcpClient.listCards(phaseId);
                }
                
                case "updateCard" -> {
                    String cardId = (String) params.get("cardId");
                    String title = (String) params.get("title");
                    @SuppressWarnings("unchecked")
                    Map<String, Object> fields = (Map<String, Object>) params.get("fields");
                    yield mcpClient.updateCard(cardId, title, fields);
                }
                
                case "moveCard" -> {
                    String cardId = (String) params.get("cardId");
                    String destinationPhaseId = (String) params.get("destinationPhaseId");
                    yield mcpClient.moveCard(cardId, destinationPhaseId);
                }
                
                case "searchCards" -> {
                    String searchTerm = (String) params.get("searchTerm");
                    yield mcpClient.searchCards(searchTerm);
                }
                
                case "createComment" -> {
                    String cardId = (String) params.get("cardId");
                    String text = (String) params.get("text");
                    yield mcpClient.createComment(cardId, text);
                }
                
                case "setCardDueDate" -> {
                    String cardId = (String) params.get("cardId");
                    String dueDate = (String) params.get("dueDate");
                    yield mcpClient.setCardDueDate(cardId, dueDate);
                }
                
                case "listLabels" -> mcpClient.listLabels();
                
                case "addLabelsToCard" -> {
                    String cardId = (String) params.get("cardId");
                    @SuppressWarnings("unchecked")
                    List<String> labelIds = (List<String>) params.get("labelIds");
                    yield mcpClient.addLabelsToCard(cardId, labelIds);
                }
                
                case "listIndustries" -> mcpClient.listIndustries();
                
                case "listFields" -> mcpClient.listFields();
                
                // Calendly Tools
                
                case "createSchedulingLink" -> {
                    String leadName = (String) params.get("leadName");
                    String leadCompany = (String) params.get("leadCompany");
                    yield mcpClient.createSchedulingLink(leadName, leadCompany);
                }
                
                default -> {
                    log.warn("Ferramenta não encontrada: {}", toolName);
                    yield "Ferramenta não encontrada: " + toolName;
                }
            };

            log.info("Ferramenta executada com sucesso");
            return result;

        } catch (Exception e) {
            log.error("Erro ao executar ferramenta {}", toolName, e);
            return "Erro ao executar a operação: " + e.getMessage();
        }
    }
}
