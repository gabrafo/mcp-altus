# Frontend

## Visão Geral

Interface web da aplicação de chat conversacional com IA. Fornece uma interface simples e moderna para os usuários interagirem com o assistente de vendas baseado em Gemini AI, que pode gerenciar leads no Pipefy e agendar reuniões no Calendly.

## Tecnologias

- **Angular 20.3** - Framework frontend principal
- **TypeScript 5.9** - Linguagem de programação
- **RxJS 7.8** - Biblioteca para programação reativa
- **Nginx** - Servidor web para produção (container Docker)
- **Docker** - Containerização da aplicação

## Estrutura do Projeto

```
frontend/
├── src/
│   ├── app/
│   │   ├── pages/
│   │   │   └── chat/         # Componente principal de chat
│   │   ├── services/
│   │   │   └── chat.ts       # Serviço HTTP para comunicação com API
│   │   ├── app.config.ts     # Configuração da aplicação
│   │   └── app.routes.ts     # Rotas da aplicação
│   ├── index.html            # HTML principal
│   ├── main.ts               # Ponto de entrada da aplicação
│   └── styles.css            # Estilos globais
├── angular.json              # Configuração do Angular
├── package.json              # Dependências npm
└── nginx.conf                # Configuração do Nginx para produção
```

## Funcionalidades

### Interface de Chat
- Campo de entrada para mensagens do usuário
- Exibição do histórico de mensagens (usuário e assistente)
- Indicador visual de carregamento durante processamento
- Design responsivo para diferentes tamanhos de tela

### Comunicação com Backend
- Envio de mensagens para a API do Conversational AI
- Recebimento de respostas do Gemini
- Manutenção de contexto conversacional
- Tratamento de erros de comunicação

### Sistema de Identificação (UUID)

O frontend utiliza um sistema simples de identificação baseado em UUID:

**Como funciona:**
1. Na primeira mensagem, o backend gera um UUID único (ex: `a1b2c3d4-e5f6-7890-abcd-ef1234567890`)
2. Este UUID é enviado de volta no header da resposta (`X-User-Id`)
3. O frontend salva o UUID no localStorage do navegador
4. Em todas as próximas mensagens, o UUID é enviado no header da requisição
5. O backend usa o UUID para recuperar e manter o histórico da conversa

**Persistência:**
- O histórico de conversas é mantido mesmo após fechar o navegador
- Ao reabrir, o frontend busca o UUID do localStorage e carrega o histórico anterior
- Limpar os dados do navegador (localStorage) fará você perder acesso ao histórico

**Importante:** Este é um sistema de identificação simples, não uma autenticação segura. Qualquer pessoa com acesso ao seu navegador pode ver suas conversas.

## Configuração

O frontend se comunica com o backend através da URL configurada no serviço de chat. Por padrão, a aplicação espera que o backend esteja disponível em:

- **Desenvolvimento**: http://localhost:8080
- **Produção (Docker)**: http://conversational-ai:8080

## Executando Localmente

### Modo Desenvolvimento
```bash
cd frontend
npm install
npm start
```

Acesse: http://localhost:4200

### Modo Produção (Docker)
```bash
docker-compose up frontend
```

Acesse: http://localhost:4200

## Build para Produção

```bash
cd frontend
npm run build
```

Os arquivos otimizados serão gerados no diretório `dist/`.

## Scripts Disponíveis

- `npm start` - Inicia servidor de desenvolvimento
- `npm run build` - Gera build de produção
- `npm run watch` - Modo watch para desenvolvimento

## Interação com o Assistente

O usuário pode solicitar ao assistente ações como:

### Gerenciamento de Leads
- "Crie um lead para a empresa TechCorp"
- "Liste todos os leads na fase de negociação"
- "Mova o lead João Silva para a fase de proposta"
- "Busque leads da empresa XYZ"

### Agendamento
- "Crie um link de agendamento para o lead Maria Santos da empresa ABC"
- "Gere um link do Calendly para reunião com José Oliveira"

### Consultas
- "Quais são as fases do pipeline?"
- "Liste as indústrias disponíveis"
- "Mostre os campos obrigatórios para criar um lead"

O Gemini processa as solicitações, invoca as ferramentas necessárias através do MCP Server e retorna uma resposta em linguagem natural.
