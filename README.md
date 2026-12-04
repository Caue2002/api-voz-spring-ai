# API Inteligente com Reconhecimento de Fala e Spring Boot

> Desafio DIO — trilha Spring Boot, módulo **05-spring-ai**.
> API de orçamento que processa **comandos de voz** com IA: recebe áudio, transcreve,
> executa tool calling em casos de uso reais e responde em áudio.

## O que o projeto faz

O usuário envia um arquivo de áudio (ex.: "gastei oitenta reais no mercado") e a API:

1. **Transcreve** o áudio em texto (Gemini Transcribe);
2. **Entende a intenção** e chama a ferramenta correta via *tool calling* (registrar gasto,
   listar transações, resumir gastos por período);
3. **Executa o caso de uso** real da aplicação (persistência em banco);
4. **Gera a resposta em áudio** (Gemini TTS) e devolve um arquivo de áudio.

Além do fluxo de voz, a mesma regra de negócio é exposta via REST para integração e testes.

## Arquitetura

Arquitetura hexagonal (ports & adapters) em três camadas:

```
src/main/java/dio/budgeting/
├── domain/                  # Modelo de domínio puro (sem Spring)
│   ├── Transaction.java     # Entidade com invariantes validadas no construtor
│   ├── Category.java        # Enum de categorias de gasto
│   ├── TransactionRepository.java   # Contrato (porta) do repositório
│   └── DomainException / TransactionNotFoundException
├── application/             # Casos de uso — usados por REST e por tools da IA
│   ├── PersistTransactionUseCase.java        # @Tool persist-transaction
│   ├── ListTransactionsByCategoryUseCase.java# @Tool list-transactions-by-category
│   ├── ListAllTransactionsUseCase.java       # @Tool list-all-transactions
│   └── SpendingSummaryUseCase.java           # @Tool get-spending-summary / list-transactions-by-period
└── infrastructure/          # Adaptadores
    ├── ai/VoiceTransactionAssistant.java     # Orquestra STT → ChatClient → TTS
    ├── http/                # Controllers REST + exception handler (ProblemDetail)
    └── persistence/         # JPA entities, repositórios Spring Data
```

A regra de negócio nunca conhece Spring AI nem HTTP — a IA apenas *chama* os use cases
via anotações `@Tool`, o que mantém o domínio testável e independente do provedor.

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 25 |
| Framework | Spring Boot 4.0.5 |
| IA | Spring AI 2.1 (Google Gemini: transcrição, chat e TTS) |
| Persistência | Spring Data JPA + MySQL 9.6 (H2 nos testes) |
| Build | Gradle 9.4 (wrapper) + Lombok |
| API docs | springdoc-openapi (Swagger UI) |
| Observabilidade | Spring Actuator + Micrometer + Prometheus |
| Containers | Dockerfile multi-stage + Docker Compose |

## Como executar

### Pré-requisitos

- JDK 25+
- Docker (para o MySQL) — *opcional para testes*
- Chave gratuita do Google AI Studio (`GEMINI_API_KEY` — https://aistudio.google.com/apikey)

### Desenvolvimento local

```bash
# 1. Subir o banco (opcional: o Spring Docker Compose faz isso automaticamente no bootRun)
docker compose up -d

# 2. Configurar a chave
export GEMINI_API_KEY="sua_chave_aqui"   # Windows PowerShell: $env:GEMINI_API_KEY="sua_chave"

# 3. Rodar
./gradlew bootRun
```

### Produção (containerizado)

```bash
export GEMINI_API_KEY="sua_chave_aqui"
docker compose -f compose.prod.yml up --build
```

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/transactions` | Cria transação (REST) |
| `GET` | `/transactions` | Lista todas as transações |
| `GET` | `/transactions/{category}` | Lista por categoria (`GROCERIES`, `PHARMA`, `RESTAURANT`, ...) |
| `GET` | `/transactions/summary?startDate=AAAA-MM-DD&endDate=AAAA-MM-DD` | Resumo de gastos no período |
| `DELETE` | `/transactions/{id}` | Remove transação por UUID |
| `POST` | `/transactions/ai` | **Endpoint de voz** — multipart `file`, retorna `audio/wav` |
| `GET` | `/swagger-ui.html` | Documentação interativa da API |
| `GET` | `/actuator/prometheus` | Métricas no formato Prometheus |
| `GET` | `/actuator/health` | Health check |

### Exemplos

Criar transação:

```bash
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"Mercado", "category":"GROCERIES", "amount":8050}'
```

Resumo do mês:

```bash
curl "http://localhost:8080/transactions/summary?startDate=2026-12-01&endDate=2026-12-31"
```

Comando de voz (retorna MP3):

```bash
curl -X POST http://localhost:8080/transactions/ai \
  -F "file=@gravacao.m4a"
```

## Melhorias implementadas sobre o projeto base

1. **Novas tools de consulta para a IA** — a voz agora responde "quanto gastei esse mês?"
   (`get-spending-summary`) e "quais foram meus gastos?" (`list-all-transactions`,
   `list-transactions-by-period`), não apenas registra gastos.
2. **Validação de domínio** — `Transaction` rejeita descrição vazia, valor ≤ 0 e
   categoria nula já no construtor, protegendo REST *e* tool calling. Bean Validation
   (`@NotBlank`, `@Positive`) nas bordas HTTP.
3. **Novas categorias** — enum expandido para 9 categorias de gasto.
4. **`createdAt` nas transações** — habilita consultas por período e auditoria.
5. **Conversão correta centavos → reais** — correção de bug do projeto base que
   exibia `8050.0` em vez de `80.50`.
6. **Fallback de voz** — se a IA falhar, a API ainda responde em áudio com mensagem
   de desculpas em vez de um erro mudo.
7. **Tratamento de erros padronizado** — `@RestControllerAdvice` com
   `ProblemDetail` (RFC 7807): 400 validação, 404 não encontrado, 500 genérico.
8. **Novos endpoints REST** — `GET /transactions`, `GET /transactions/summary`,
   `DELETE /transactions/{id}`.
9. **Observabilidade** — métricas Micrometer (`voice.transcription`, `voice.chat`,
   `voice.tts`, `rest.*`) expostas via Actuator/Prometheus.
10. **Documentação OpenAPI** — Swagger UI gerada automaticamente.
11. **Testes** — 32 testes: unitários de domínio/use cases/controller com Mockito,
    `@DataJpaTest` com H2 para o repositório JPA, ITs de integração com Gemini
    (executam apenas com `GEMINI_API_KEY`).
12. **Dockerfile multi-stage** + `compose.prod.yml` para deploy containerizado.

## Testes

```bash
./gradlew test          # unitários + slice tests (H2, sem chave de API)
./gradlew build         # compila + testa + gera bootJar
```

Os testes de integração (`*IT`) exigem `GEMINI_API_KEY` e são ignorados automaticamente
sem ela (`@EnabledIfEnvironmentVariable`).

## O que aprendi

- Como o **tool calling** do Spring AI conecta linguagem natural a casos de uso reais
  sem acoplar o domínio ao provedor de IA;
- Separação entre **STT → raciocínio → TTS** e onde cada responsabilidade mora;
- Vantagens da **arquitetura hexagonal**: trocar OpenAI por outro provider só afeta
  a camada de infraestrutura;
- Validação em **invariantes de domínio** vs. validação na borda (Bean Validation);
- **Micrometer** para medir latência de cada etapa do pipeline de voz;
- Diferenças do **Spring Boot 4**: módulos de teste separados
  (`spring-boot-starter-data-jpa-test`) e pacotes reorganizados.

## Melhorias futuras

- Flyway/Liquibase para versionamento de schema (hoje `ddl-auto=update`);
- Autenticação/autorização (JWT) e multi-usuário;
- Métricas de custo por requisição à API do Gemini;
- Fila assíncrona para processamento de áudio (latência Gemini STT+TTS é alta);
- Suporte a mais providers de IA (abstração sobre `ChatModel`/`TranscriptionModel`).

---

*Projeto desenvolvido como evolução do desafio DIO "API Inteligente com
Reconhecimento de Fala e Spring Boot", com base na trilha
[dio-spring-boot-learning-track](https://github.com/digitalinnovationone/dio-spring-boot-learning-track).*
