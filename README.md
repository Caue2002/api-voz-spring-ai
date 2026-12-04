# API Inteligente com Reconhecimento de Fala e Spring Boot

> Desafio DIO, trilha Spring Boot, módulo 05-spring-ai.
> API de orçamento que entende comandos de voz: recebe um áudio, transcreve,
> executa a ação certa no sistema e responde falando.

## O que o projeto faz

O usuário manda um arquivo de áudio, por exemplo "gastei oitenta reais no mercado", e a API faz o seguinte:

1. Transcreve o áudio em texto com o Gemini Transcribe.
2. Entende o que a pessoa quer e chama a ferramenta certa (registrar gasto, listar transações ou resumir gastos por período).
3. Executa a ação de verdade, salvando ou consultando o banco de dados.
4. Responde em áudio com o Gemini TTS e devolve um arquivo WAV.

Os mesmos casos de uso também ficam disponíveis via REST, então dá para testar tudo sem microfone.

## Arquitetura

Arquitetura hexagonal em três camadas:

```
src/main/java/dio/budgeting/
├── domain/                  # Regras de negócio puras, sem Spring
│   ├── Transaction.java     # Transação com validações no construtor
│   ├── Category.java        # Categorias de gasto
│   ├── TransactionRepository.java   # Contrato do repositório
│   └── DomainException / TransactionNotFoundException
├── application/             # Casos de uso usados por REST e pelas tools da IA
│   ├── PersistTransactionUseCase.java         # @Tool persist-transaction
│   ├── ListTransactionsByCategoryUseCase.java # @Tool list-transactions-by-category
│   ├── ListAllTransactionsUseCase.java        # @Tool list-all-transactions
│   └── SpendingSummaryUseCase.java            # @Tool get-spending-summary / list-transactions-by-period
└── infrastructure/          # Adaptadores
    ├── ai/VoiceTransactionAssistant.java      # Orquestra transcrição, chat e voz
    ├── http/                # Controllers REST e tratamento de erros
    └── persistence/         # Entidades JPA e repositórios Spring Data
```

A regra de negócio não conhece Spring AI nem HTTP. A IA apenas chama os casos de uso
através das anotações `@Tool`, o que deixa o domínio testável e independente do provedor.

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 25 |
| Framework | Spring Boot 4.0.5 |
| IA | Spring AI 2.1 (Google Gemini: transcrição, chat e TTS) |
| Banco | Spring Data JPA + MySQL 9.6 (H2 para desenvolvimento e testes) |
| Build | Gradle 9.4 (wrapper) + Lombok |
| Docs da API | springdoc-openapi (Swagger UI) |
| Monitoramento | Spring Actuator + Micrometer + Prometheus |
| Containers | Dockerfile multi-stage + Docker Compose |

## Como executar

### Pré-requisitos

- JDK 25 ou superior
- Chave gratuita do Google AI Studio em https://aistudio.google.com/apikey (`GEMINI_API_KEY`)
- Docker, apenas se quiser usar MySQL

Dica: se preferir, guarde a chave num arquivo `.env` na raiz do projeto e carregue antes de rodar
(`set -a && source .env && set +a` no bash, ou `$env:GEMINI_API_KEY="..."` no PowerShell).

### Opção 1: sem Docker (padrão, H2 em memória)

O projeto sobe direto com H2 embutido. Os dados somem quando a aplicação reinicia.

```bash
export GEMINI_API_KEY="sua_chave"   # PowerShell: $env:GEMINI_API_KEY="sua_chave"
./gradlew bootRun
```

### Opção 2: com Docker (MySQL)

```bash
docker compose up -d
export GEMINI_API_KEY="sua_chave"
export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3307/transaction
export SPRING_DATASOURCE_USERNAME=app
export SPRING_DATASOURCE_PASSWORD=app
./gradlew bootRun
```

### Produção (containerizado)

```bash
export GEMINI_API_KEY="sua_chave"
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
| `POST` | `/transactions/ai` | Endpoint de voz, recebe multipart `file` e devolve `audio/wav` |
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

Comando de voz (devolve WAV):

```bash
curl -X POST http://localhost:8080/transactions/ai \
  -F "file=@gravacao.m4a" -o resposta.wav
```

## Melhorias sobre o projeto base

1. Novas tools de consulta para a IA. A voz agora responde "quanto gastei esse mês?" e "quais foram meus gastos?", e não apenas registra gastos.
2. Validação de domínio. `Transaction` rejeita descrição vazia, valor menor ou igual a zero e categoria nula já no construtor, protegendo REST e tool calling.
3. Novas categorias de gasto, o enum foi de 3 para 9.
4. Campo `createdAt` nas transações, o que permite consultas por período e auditoria.
5. Correção de bug do projeto base: valores em centavos agora aparecem como reais (80.50 e não 8050.0).
6. Fallback de voz: se a IA falhar, a API ainda responde em áudio pedindo para tentar de novo.
7. Tratamento de erros padronizado com `ProblemDetail`: 400 para validação, 404 para não encontrado e 503 quando o serviço de voz está fora.
8. Novos endpoints REST de listagem, resumo e exclusão.
9. Métricas de cada etapa do pipeline de voz (transcrição, chat e TTS) expostas via Prometheus.
10. Swagger UI gerada automaticamente.
11. Testes: 30 testes unitários e de persistência com Mockito e H2, mais um teste de integração com Gemini que só roda com `GEMINI_API_KEY`.
12. Dockerfile multi-stage e `compose.prod.yml` para deploy containerizado.
13. Suporte a execução local sem Docker usando H2.

## Testes

```bash
./gradlew test     # testes unitários e de banco (H2, sem chave de API)
./gradlew build    # compila, testa e gera o bootJar
```

Os testes de integração (`GoogleGenAiIT`) só executam quando `GEMINI_API_KEY` está definida.

## O que aprendi

- Como o tool calling do Spring AI conecta linguagem natural a casos de uso reais sem acoplar o domínio à IA.
- A separação entre transcrever, entender e responder, e onde cada responsabilidade deve morar.
- As vantagens da arquitetura hexagonal: trocar de provedor de IA só mexe na infraestrutura.
- A diferença entre validar no domínio e validar na borda da API.
- Como medir latência de cada etapa com Micrometer.
- As mudanças do Spring Boot 4, com módulos de teste separados e pacotes reorganizados.

## Melhorias futuras

- Flyway ou Liquibase para versionar o schema do banco;
- Autenticação com JWT e suporte a mais de um usuário;
- Métricas de custo por requisição ao Gemini;
- Processamento assíncrono de áudio, já que a latência de transcrição e voz é alta;
- Abstração para suportar mais de um provedor de IA.

---

*Projeto desenvolvido como evolução do desafio DIO "API Inteligente com
Reconhecimento de Fala e Spring Boot", com base na trilha
[dio-spring-boot-learning-track](https://github.com/digitalinnovationone/dio-spring-boot-learning-track).*
