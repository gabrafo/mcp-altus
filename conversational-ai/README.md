# Conversational AI

## Visão Geral

Este é o backend principal da aplicação, responsável por gerenciar conversas com inteligência artificial utilizando o Google Gemini. O serviço processa mensagens dos usuários, mantém histórico de conversas e permite que o Gemini utilize ferramentas externas através do MCP (Model Context Protocol) Server.

## Tecnologias

- **Spring Boot 3.5.7** - Framework principal para construção da API REST
- **Java 21** - Versão da linguagem Java utilizada
- **Spring AI** - Framework para integração com modelos de IA (Gemini)
- **MongoDB** - Banco de dados NoSQL para persistência de conversas
- **Spring Data MongoDB** - Abstração para acesso ao MongoDB
- **MCP Client** - Cliente para comunicação com o MCP Server via SSE (Server-Sent Events)
- **SpringDoc OpenAPI** - Documentação automática da API REST
- **Docker** - Containerização da aplicação

## Funcionalidades

### Gerenciamento de Conversas
- Criar novas conversas para usuários
- Adicionar mensagens ao histórico
- Recuperar histórico completo de conversas
- Limpar histórico de conversas

### Integração com Gemini AI
- Processamento de mensagens do usuário utilizando o modelo Gemini
- Manutenção de contexto conversacional (histórico)
- Suporte a tool calling: o Gemini pode invocar ferramentas do MCP Server

### Integração MCP (Model Context Protocol)
- Conexão com o MCP Server via SSE para disponibilizar ferramentas ao Gemini
- As ferramentas incluem operações no Pipefy e Calendly

## Arquitetura

```
conversational-ai/
├── controllers/    # Endpoints REST para chat
├── services/       # Lógica de negócio (gerenciamento de conversas)
├── clients/        # Clientes HTTP (Gemini AI, MCP Server)
├── repositories/   # Acesso ao MongoDB
├── model/
│   ├── entities/   # Entidades do banco (Conversation, Message)
│   ├── dtos/       # Objetos de transferência de dados
│   └── enums/      # Enumerações (Role)
└── config/         # Configurações (Gemini, CORS, etc)
```

## Configuração

O serviço requer as seguintes variáveis de ambiente:

- `SERVER_PORT` - Porta do servidor (padrão: 8080)
- `MONGODB_HOST` - Host do MongoDB
- `MONGODB_PORT` - Porta do MongoDB
- `MONGODB_DATABASE` - Nome do banco de dados
- `MONGODB_USERNAME` - Usuário do MongoDB
- `MONGODB_PASSWORD` - Senha do MongoDB
- `GEMINI_API_KEY` - Chave de API do Google Gemini
- `MCP_SERVER_URL` - URL do MCP Server (ex: http://mcp-server:8081/sse)
- `MCP_CLIENT_ENABLED` - Habilita/desabilita integração com MCP (true/false)

## Sistema de Identificação de Usuários

O serviço utiliza UUID para identificar usuários de forma simples:

- **Novo usuário**: Se a requisição não contém o header `X-User-Id`, um novo UUID é gerado automaticamente
- **Usuário existente**: O UUID é enviado no header `X-User-Id` para recuperar a conversa existente
- **Persistência**: Todas as conversas são salvas no MongoDB associadas ao UUID do usuário

Este UUID permite manter o histórico de conversas sem necessidade de sistema de login tradicional.

## Endpoints Principais

- `POST /api/conversations` - Enviar mensagem e receber resposta do Gemini
  - Header opcional: `X-User-Id` (se ausente, gera novo UUID)
  - Resposta inclui header `X-User-Id` com o UUID do usuário
- `GET /api/conversations/{userId}` - Recuperar histórico de conversa
- `DELETE /api/conversations/{userId}` - Limpar histórico de conversa

## Documentação da API

Após iniciar o serviço, acesse:
- Swagger UI: http://localhost:8080/swagger-ui.html
