# BudgetLens 💡

> Análise inteligente de extratos bancários com categorização automática via IA e geração de insights financeiros.

![CI](https://img.shields.io/github/actions/workflow/status/seu-usuario/budgetlens/ci.yml?branch=main&label=CI&logo=github)
![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen?logo=springboot)
![Angular](https://img.shields.io/badge/Angular-17-red?logo=angular)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)

---

## O problema que o BudgetLens resolve

Aplicativos bancários mostram seus gastos — mas raramente explicam seus **padrões**. Você sabe que gastou R$ 1.200 em dezembro, mas não consegue responder: quanto foi comida? Quanto foi lazer? Estou gastando mais do que no mês passado?

O BudgetLens lê o extrato que seu banco já disponibiliza (em CSV) e faz o trabalho pesado: **categoriza cada transação automaticamente usando IA**, aprende com suas correções e gera insights que nenhum app bancário oferece — como "seus gastos com delivery subiram 34% em relação ao mês anterior" ou "você tem uma despesa recorrente que pode estar esquecida".

A diferença central: o sistema **aprende**. Quando você corrige uma categoria, o padrão é salvo. Na próxima vez que "IFOOD*PEDIDO" aparecer, ele já sabe. Sem regras manuais, sem configuração.

---

## Demo / Screenshots

> 📸 _Screenshots e GIF de demonstração — adicionar após primeira execução_
>
> Telas implementadas:
> 1. **Login / Registro** — autenticação JWT
> 2. **Upload** — drag & drop + polling de status em tempo real
> 3. **Dashboard** — cards de resumo + gráfico de pizza + tabela paginada com correção inline
> 4. **Insights** — cards gerados pela IA com tipagem visual (tendência, alerta, conquista)

---

## Arquitetura

```mermaid
flowchart TD
    A[Usuário] -->|Upload CSV| B[Angular 17 SPA]
    B -->|POST /api/statements/upload| C[Spring Boot API]
    C --> D[ParserFactory\nStrategy Pattern]
    D -->|NubankCsvParser\nGenericBankCsvParser| E[TransactionEntity\nPostgreSQL]
    B -->|POST /api/statements/id/process| C
    C -->|JobLauncher| F[Spring Batch Job]
    F --> G{Chain of Responsibility}
    G -->|1º UserCorrection| H[(PostgreSQL\nuser_corrections)]
    G -->|2º LEARNED| H
    G -->|3º AI_CACHED| I[(Redis\nCache)]
    G -->|4º AI| J[OpenAI API\ngpt-4o-mini]
    G -->|5º Fallback| K[Categoria: Outros]
    F -->|JobExecutionListener| L[InsightGeneratorService]
    L --> J
    B -->|GET /api/statements/id/status| C
    B -->|GET /api/statements/id/summary| C
    B -->|GET /api/statements/id/insights| C
    N[Swagger UI] -.->|/swagger-ui.html| C
    M[Actuator] -.->|/actuator/health| C
```

### Por que Spring Batch e não um loop simples?

Um loop simples em um `@Service` não tem **retry automático**, não tem **rastreabilidade de execução**, não consegue ser pausado e retomado, e falha silenciosamente sem deixar rastro. Com Spring Batch:

- Cada execução fica registrada em `BATCH_JOB_EXECUTION` com timestamp, status e metadados
- O `JpaPagingItemReader` lê as transações em páginas de 50, sem carregar tudo na memória
- Se uma transação falhar na categorização, o `skip` isola o erro sem derrubar o job inteiro
- O cliente faz polling de status via `GET /api/statements/{id}/status` — UX simples, processamento robusto

### Chain of Responsibility na categorização

A prioridade é imutável e nunca deve ser revertida:

```
UserCorrection → LEARNED → AI_CACHED → OpenAI API → Fallback "Outros"
```

Isso garante que a correção explícita do usuário sempre prevalece sobre qualquer sugestão da IA, e que o cache evita chamadas redundantes para o mesmo estabelecimento.

### Sistema de aprendizado

Quando o usuário corrige "IFOOD*PEDIDO999" de "Outros" para "Alimentação", o sistema:
1. Salva a correção com o padrão normalizado `"ifood"` em `user_corrections`
2. Propaga `source=LEARNED` para todas as transações similares do mesmo extrato
3. Em extratos futuros, `"IFOOD*QUALQUERCOISA"` é categorizado sem consultar a IA

---

## Stack e decisões técnicas

| Tecnologia | Versão | Motivo da escolha |
|---|---|---|
| Java | 17 | LTS atual; records e sealed classes |
| Spring Boot | 3.3 | Ecossistema maduro; RestClient nativo |
| Spring Batch | 5.x | Pipeline robusto com retry, skip e rastreabilidade |
| Spring Security + JWT | jjwt 0.12 | Stateless auth; adequado para SPA |
| PostgreSQL | 16 | Confiável, suporte a JSON, excelente para queries analíticas |
| Redis | 7 | Cache distribuído (Stateless) para escalabilidade horizontal |
| OpenAPI/Swagger | 2.5 | Documentação interativa e auto-gerada (`/swagger-ui.html`) |
| Actuator | 3.3 | Métricas e Healthchecks prontos para produção |
| Docker | — | Orquestração Fullstack transparente via `docker-compose` |
| Flyway | 10.x | Migrations versionadas e rastreáveis |
| gpt-4o-mini | — | Custo ~$0.0001/100 transações; `temperature: 0` = determinístico |
| Angular | 17 | Standalone components + lazy loading por rota |
| Angular Material | 17 | Design system coerente; acessibilidade built-in |
| Chart.js | 4.x | Leve, sem dependência de framework |

---

## 🚀 Como rodar (Docker Fullstack)

A maneira mais fácil de rodar o projeto inteiro é usando o **Docker Compose**. Ele vai subir o Banco de Dados, o Redis, o Backend e o Frontend (servido via Nginx).

1. Crie o arquivo `.env` na raiz do projeto (use o `.env.example` como base) e adicione sua chave da OpenAI:
   ```env
   OPENAI_API_KEY=sk-sua-chave-aqui
   ```
2. Na pasta raiz do projeto, execute:
   ```bash
   docker-compose up --build
   ```
3. Acesse a aplicação:
   - **Frontend**: http://localhost
   - **Swagger (Backend)**: http://localhost:8080/swagger-ui.html

**Por `gpt-4o-mini` e não GPT-4?** Categorizar uma transação é uma tarefa trivial de classificação. Modelos mais potentes seriam desperdício de custo sem ganho mensurável. Com `max_tokens: 20` e `temperature: 0`, a resposta é apenas o nome da categoria — rápida e determinística.

**Por Clean Architecture?** Separa o domínio da infraestrutura. Trocar PostgreSQL por outro banco, ou OpenAI por outro LLM, não toca a lógica de negócio. Os testes de `Service` rodam sem banco, sem Docker, sem internet.

---

## Como rodar localmente

### Pré-requisitos
- Java 17 (`java -version`)
- Maven 3.9+ (`mvn -version`)
- Node.js 18+ e npm (`node -version`)
- Docker Desktop rodando

### Passo a passo

```bash
# 1. Clone o repositório
git clone https://github.com/seu-usuario/budgetlens.git
cd budgetlens

# 2. Suba o banco de dados
docker-compose up -d

# 3. Configure a chave da OpenAI
export OPENAI_API_KEY=sk-...

# 4. Suba o backend
cd backend
mvn spring-boot:run -Dspring.profiles.active=dev

# 5. Em outro terminal, suba o frontend
cd frontend
npm install
npm start   # proxy automático para http://localhost:8080
```

Acesse: **http://localhost:4200**

### Variáveis de ambiente

| Variável | Obrigatória | Descrição |
|---|---|---|
| `OPENAI_API_KEY` | Sim | Chave da API da OpenAI |
| `DB_URL` | Não | Override da URL do banco (padrão: `jdbc:postgresql://localhost:5432/budgetlens`) |
| `DB_USERNAME` | Não | Usuário do banco (padrão: `budgetlens`) |
| `DB_PASSWORD` | Não | Senha do banco (padrão: `budgetlens123`) |

---

## Endpoints da API

| Método | Endpoint | Descrição | Auth |
|---|---|---|---|
| POST | `/api/auth/register` | Criar conta | Não |
| POST | `/api/auth/login` | Autenticar | Não |
| POST | `/api/statements/upload` | Upload de extrato CSV | Sim |
| POST | `/api/statements/{id}/process` | Disparar categorização | Sim |
| GET | `/api/statements/{id}/status` | Status do processamento | Sim |
| GET | `/api/statements` | Listar extratos do usuário | Sim |
| GET | `/api/statements/{id}/summary` | Resumo financeiro (dashboard) | Sim |
| GET | `/api/statements/{id}/insights` | Insights gerados pela IA | Sim |
| GET | `/api/statements/{id}/transactions` | Transações paginadas (filtro por categoria) | Sim |
| PATCH | `/api/transactions/{id}/category` | Corrigir categoria de uma transação | Sim |
| GET | `/api/categories` | Listar categorias disponíveis | Sim |

---

## Testes

```bash
cd backend
mvn test
```

Cobertura inclui:
- `UserCorrectionServiceTest` — lógica de aprendizado e propagação de padrões
- `InsightGeneratorServiceTest` — parsing robusto de JSON do LLM (fallbacks incluídos)
- `StatementSummaryServiceTest` — cálculo de receitas, despesas e breakdown por categoria
- `AuthControllerTest` — registro, login, token inválido, email duplicado

Os testes de integração (`*IT`) usam **Testcontainers** — sobem um PostgreSQL real em Docker, sem mocks de banco.

---

## O que aprendi / decisões de design

- **Cache antes de custo.** A primeira versão chamava a OpenAI para cada transação. Com normalização de descrição e `ConcurrentHashMap`, o volume de chamadas caiu ~70% em extratos reais do Nubank.

- **Separar entidade JPA do modelo de domínio tem custo real.** Mappers adicionam ~30% de código de infraestrutura, mas a liberdade de testar o domínio sem Spring compensa — especialmente quando a lógica de negócio cresce.

- **O usuário não quer ver "BATCH_STARTED".** O polling de status com estados simplificados (PENDING → PROCESSING → CATEGORIZED → INSIGHTS_READY) foi uma decisão de UX, não técnica. O Spring Batch tem muito mais estados internos — todos ocultados do frontend.

- **Insight que falha não pode derrubar a categorização.** Aprendi isso na prática: a primeira versão do `JobExecutionListener` propagava exceções do `InsightGeneratorService`. Um timeout da OpenAI apagava horas de categorização. O try/catch com log é intencional, não preguiça.

---

## Estrutura do repositório

```
budgetlens/
├── backend/          # API Spring Boot
│   ├── src/
│   │   ├── main/java/com/budgetlens/
│   │   │   ├── domain/          # Modelos puros e interfaces
│   │   │   ├── application/     # Serviços e DTOs
│   │   │   ├── infrastructure/  # JPA, Batch, AI, Parsers
│   │   │   └── presentation/    # Controllers REST
│   │   └── resources/
│   │       └── db/migration/    # Scripts Flyway
│   └── Dockerfile
├── frontend/         # SPA Angular 17
│   └── src/app/
│       ├── core/     # Auth, Services, Models
│       ├── features/ # Telas: auth, upload, dashboard, insights
│       └── shared/   # Navbar, Pipes, Componentes reutilizáveis
├── docker-compose.yml
└── .github/workflows/ci.yml
```

---

*Desenvolvido por João Gabriel | [joaogabrielnb43@gmail.com](mailto:joaogabrielnb43@gmail.com)*
