package dev.gabrafo.mcp_server.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.gabrafo.mcp_server.dto.CalendlyEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

@Service
public class CalendlyClient {

    private static final Logger log = LoggerFactory.getLogger(CalendlyClient.class);
    private static final String CALENDLY_API_URL = "https://api.calendly.com";
    
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String userUri;
    private final String eventTypeUri;

    public CalendlyClient(
            @Value("${calendly.api.token}") String apiToken,
            @Value("${calendly.user.uri}") String userUri,
            @Value("${calendly.event.type.uri}") String eventTypeUri) {
        
        this.userUri = userUri;
        this.eventTypeUri = eventTypeUri;
        this.objectMapper = new ObjectMapper();
        
        this.restClient = RestClient.builder()
                .baseUrl(CALENDLY_API_URL)
                .defaultHeader("Authorization", "Bearer " + apiToken)
                .defaultHeader("Content-Type", "application/json")
                .build();
        
        log.info("CalendlyClient inicializado");
        log.info("User URI: {}", userUri);
        log.info("Event Type URI: {}", eventTypeUri);
    }

    public CalendlyEventDTO createSchedulingLink(String leadName, String leadCompany) {
        log.info("Criando scheduling link para: {} - {}", leadName, leadCompany);
        
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("max_event_count", 1);
            requestBody.put("owner", eventTypeUri);
            requestBody.put("owner_type", "EventType");
            
            String response = restClient.post()
                    .uri("/scheduling_links")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
            
            log.info("Resposta do Calendly: {}", response);
            
            JsonNode jsonNode = objectMapper.readTree(response);
            JsonNode resource = jsonNode.get("resource");
            
            if (resource == null) {
                log.error("Campo 'resource' não encontrado na resposta: {}", response);
                throw new RuntimeException("Resposta inválida do Calendly: campo 'resource' não encontrado");
            }
            
            JsonNode bookingUrlNode = resource.get("booking_url");
            if (bookingUrlNode == null) {
                log.error("Campo 'booking_url' não encontrado no resource: {}", resource.toString());
                throw new RuntimeException("Resposta inválida do Calendly: campo 'booking_url' não encontrado");
            }
            
            String bookingUrl = bookingUrlNode.asText();
            String createdAt = resource.has("created_at") ? resource.get("created_at").asText() : null;
            
            log.info("Scheduling link criado com sucesso: {}", bookingUrl);
            
            return new CalendlyEventDTO(
                    bookingUrl,
                    eventTypeUri,
                    userUri,
                    createdAt,
                    "active"
            );
            
        } catch (Exception e) {
            log.error("Erro ao criar scheduling link para {} - {}", leadName, leadCompany, e);
            throw new RuntimeException("Falha ao criar scheduling link: " + e.getMessage(), e);
        }
    }

    public String getUserInfo() {
        log.info("Buscando informações do usuário");
        
        try {
            String response = restClient.get()
                    .uri("/users/me")
                    .retrieve()
                    .body(String.class);
            
            log.info("Informações do usuário obtidas com sucesso");
            return response;
            
        } catch (Exception e) {
            log.error("Erro ao buscar informações do usuário", e);
            throw new RuntimeException("Falha ao buscar informações do usuário: " + e.getMessage(), e);
        }
    }
}

