package dev.gabrafo.mcp_server.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.gabrafo.mcp_server.clients.CalendlyClient;
import dev.gabrafo.mcp_server.dto.CalendlyEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class CalendlyTools {

    private static final Logger log = LoggerFactory.getLogger(CalendlyTools.class);

    private final CalendlyClient calendlyClient;
    private final ObjectMapper objectMapper;

    public CalendlyTools(CalendlyClient calendlyClient) {
        this.calendlyClient = calendlyClient;
        this.objectMapper = new ObjectMapper();
    }

    @Tool(
            description = """
                    Cria um link de agendamento do Calendly para o lead escolher o melhor horário.
                    O lead receberá um link onde pode ver os horários disponíveis e agendar a reunião.
                    
                    IMPORTANTE:
                    - O link é único por lead
                    - O lead escolhe o horário disponível (não precisa coordenar)
                    - Notificações automáticas são enviadas
                    - Duração é definida pelo Event Type configurado no Calendly
                    
                    Parâmetros:
                    - leadName: Nome do lead (ex: "João Silva")
                    - leadCompany: Empresa do lead (ex: "TechCorp")
                    
                    Retorna:
                    - bookingUrl: Link para enviar ao lead
                    """
    )
    public String createSchedulingLink(String leadName, String leadCompany) {
        log.info("Tool chamada: createSchedulingLink | Lead: {} - {}", leadName, leadCompany);
        
        try {
            CalendlyEventDTO event = calendlyClient.createSchedulingLink(leadName, leadCompany);
            
            log.info("Scheduling link criado: {}", event.bookingUrl());
            return objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            log.error("Erro ao criar scheduling link: leadName={}, leadCompany={}", leadName, leadCompany, e);
            return "Erro ao criar scheduling link: " + e.getMessage();
        }
    }

    @Tool(
            description = """
                    Obtém informações do usuário Calendly autenticado.
                    Use para verificar se a integração está funcionando corretamente.
                    """
    )
    public String getUserInfo() {
        log.info("Tool chamada: getUserInfo");
        
        try {
            String userInfo = calendlyClient.getUserInfo();
            log.info("Informações do usuário obtidas");
            return userInfo;
        } catch (Exception e) {
            log.error("Erro ao obter informações do usuário", e);
            return "Erro ao obter informações do usuário: " + e.getMessage();
        }
    }
}

