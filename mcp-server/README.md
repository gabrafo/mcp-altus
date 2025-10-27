# MCP Server

## Visão Geral

Este é um servidor MCP (Model Context Protocol) que expõe ferramentas (tools) para serem utilizadas por agentes de IA. Ele atua como uma ponte entre o Gemini AI e serviços externos como Pipefy (CRM) e Calendly (agendamento), permitindo que o modelo de IA execute ações nesses sistemas.

## Tecnologias

- **Spring Boot 3.5.7** - Framework principal
- **Java 21** - Versão da linguagem Java
- **Spring AI MCP Server** - Implementação do protocolo MCP para expor ferramentas
- **Spring WebFlux** - Cliente HTTP reativo para chamadas assíncronas
- **Spring GraphQL** - Cliente para API GraphQL do Pipefy
- **SSE (Server-Sent Events)** - Protocolo de comunicação com clientes MCP
- **Docker** - Containerização da aplicação

## Funcionalidades

### Ferramentas do Pipefy (CRM de Vendas)

O servidor expõe 13 ferramentas para gerenciar o pipeline de vendas:

#### Gerenciamento de Cards (Leads)
- `createCard` - Criar novo lead no CRM
- `getCard` - Buscar detalhes de um lead específico
- `listCards` - Listar leads por fase ou todos
- `updateCard` - Atualizar informações de um lead
- `moveCard` - Mover lead entre fases do pipeline
- `deleteCard` - Remover lead do CRM
- `searchCards` - Buscar leads por texto

#### Interações e Acompanhamento
- `createComment` - Adicionar comentários/notas em leads
- `setCardDueDate` - Definir prazos para follow-up
- `addLabelsToCard` - Adicionar etiquetas de categorização

#### Consultas de Metadados
- `listPhases` - Listar fases do pipeline (Prospecção, Apresentação, Proposta, etc)
- `listFields` - Listar campos disponíveis para criação de leads
- `listFieldsDynamic` - Listar campos de uma fase específica
- `listIndustries` - Listar opções de indústria disponíveis
- `listLabels` - Listar etiquetas disponíveis

### Ferramentas do Calendly (Agendamento)

O servidor expõe 2 ferramentas para agendamento de reuniões:

- `createSchedulingLink` - Gerar link personalizado para o lead agendar reunião
- `getUserInfo` - Obter informações do usuário Calendly autenticado

## Arquitetura

```
mcp-server/
├── tools/          # Definição das ferramentas MCP (@Tool)
├── clients/        # Clientes HTTP (Pipefy GraphQL, Calendly REST)
├── dto/            # Objetos de transferência de dados
└── config/         # Configurações (GraphQL, MCP Server)
```

## Configuração

O serviço requer as seguintes variáveis de ambiente:

### Configuração do Servidor
- `SERVER_PORT` - Porta do servidor (padrão: 8081)

### Pipefy
- `PIPEFY_API_URL` - URL da API GraphQL (https://api.pipefy.com/graphql)
- `PIPEFY_API_TOKEN` - Token de autenticação do Pipefy
- `PIPEFY_PIPE_ID` - ID do pipeline de vendas

### Calendly
- `CALENDLY_API_TOKEN` - Token de autenticação do Calendly
- `CALENDLY_USER_URI` - URI do usuário Calendly
- `CALENDLY_EVENT_TYPE_URI` - URI do tipo de evento para agendamentos

## Protocolo MCP

O servidor implementa o Model Context Protocol, que permite:

1. **Descoberta de ferramentas**: Clientes podem listar todas as ferramentas disponíveis
2. **Invocação de ferramentas**: Clientes (como o Gemini) podem chamar ferramentas com parâmetros
3. **Comunicação via SSE**: Streaming de eventos para comunicação eficiente

### Endpoint SSE

- `GET /sse` - Endpoint para conexão MCP via Server-Sent Events

## Executando Localmente

### Com Docker Compose (recomendado)
```bash
docker-compose up mcp-server
```

### Com Maven
```bash
cd mcp-server
./mvnw spring-boot:run
```

## Fluxo de Funcionamento

1. Conversational AI conecta-se ao MCP Server via SSE
2. MCP Server registra suas ferramentas disponíveis
3. Quando o Gemini precisa executar uma ação (ex: criar lead), ele invoca a ferramenta correspondente
4. MCP Server executa a ação chamando a API externa (Pipefy/Calendly)
5. Resultado é retornado ao Gemini que formula a resposta ao usuário

## Exemplo de Uso

Quando um usuário diz "Crie um lead para a empresa TechCorp", o fluxo é:

1. Gemini identifica que precisa criar um card no Pipefy
2. Invoca a ferramenta `createCard` no MCP Server
3. MCP Server chama a API GraphQL do Pipefy
4. Pipefy cria o lead e retorna os dados
5. Gemini recebe o resultado e confirma ao usuário

