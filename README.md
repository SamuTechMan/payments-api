# API de Pagamentos

API REST em Java para criar, armazenar e consultar transações de pagamento. Cada pagamento é enviado ao gateway **Juntos Se Faz** (ambiente de Staging) e salvo em um banco PostgreSQL.

**Objetivo:** permitir criar e consultar transações de pagamento (pedidos, cobranças e e-commerce), controlando o estado de cada uma e tratando falhas da integração com o gateway.

Projeto desenvolvido como desafio técnico de back-end júnior.

**API hospedada:** não há deploy; a API roda localmente, conforme as instruções abaixo.

## Tecnologias

- Java 21 e Spring Boot 4.2.0
- Maven (via Maven Wrapper, não precisa instalar)
- Spring Data JPA, Hibernate e PostgreSQL 19
- H2 em memória para os testes
- Jakarta Validation para validar as requisições
- SpringDoc OpenAPI (Swagger UI)
- `RestClient` do Spring para chamar o gateway
- Lombok e Spring Boot Actuator

## Estrutura do projeto

O código fica em `com.payments.api`, dividido em camadas:

| Pacote | Responsabilidade |
|---|---|
| `controller` | Recebe as requisições REST e valida os dados de entrada |
| `dto` | Objetos de requisição e resposta, separados das entidades do banco |
| `service` | Regras de negócio e controle do status do pagamento |
| `client` | Comunicação HTTP com o gateway Juntos Se Faz |
| `model` | Entidade `Payment` e enums `PaymentStatus` e `PaymentMethod` |
| `repository` | Acesso ao banco de dados |
| `exception` | Exceções do projeto e tratamento global de erros (formato `ProblemDetail`, RFC 7807) |
| `config` | Configurações do Spring, como o `RestClient` |

## Como executar

### Pré-requisitos

- Java 21
- Docker e Docker Compose

### Passo a passo

**1. Configure as variáveis de ambiente**

Na raiz do projeto, copie o arquivo de exemplo:

```bash
cp .env.example .env
```

Abra o `.env` e preencha `GATEWAY_API_TOKEN` com o seu token de Staging da Juntos Se Faz. Se quiser, altere também `DB_PASSWORD`. A aplicação lê o `.env` automaticamente.

**2. Suba o banco de dados**

```bash
docker compose up -d
```

O PostgreSQL ficará disponível na porta `5433`. Para conferir se o container está rodando, use `docker ps`.

**3. Inicie a aplicação**

Linux e macOS:

```bash
./mvnw spring-boot:run
```

Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

As tabelas são criadas automaticamente pelo Hibernate (`spring.jpa.hibernate.ddl-auto=update`).

**4. Teste a API**

Com a aplicação rodando, acesse o Swagger UI em http://localhost:8080/swagger-ui.html ou use o cURL:

```bash
# Criar um pagamento
curl -X POST "http://localhost:8080/api/payments" \
  -H "Content-Type: application/json" \
  -d '{"amount": 149.90, "currency": "BRL", "method": "PIX"}'

# Consultar por ID
curl "http://localhost:8080/api/payments/{id}"

# Listar pagamentos
curl "http://localhost:8080/api/payments"
```

## Variáveis de ambiente

Modelo do arquivo `.env.example`:

```env
# PostgreSQL
DB_URL=jdbc:postgresql://localhost:5433/payments_db
DB_USER=postgres
DB_PASSWORD=postgres

# Gateway Juntos Se Faz (Staging)
GATEWAY_API_URL=https://www.juntosefaz.com.br/gateway/api/v1/payments
GATEWAY_API_TOKEN=seu_token_de_staging_aqui
```

> **Atenção:** nunca faça commit do `.env` com credenciais reais. Ele já está no `.gitignore`.

## Endpoints

| Método | Rota | Descrição | Respostas |
|---|---|---|---|
| `POST` | `/api/payments` | Cria um pagamento | `201`, `400`, `422`, `502` |
| `GET` | `/api/payments/{id}` | Busca um pagamento pelo ID | `200`, `404` |
| `GET` | `/api/payments` | Lista pagamentos, com filtros opcionais | `200` |

A documentação interativa completa está no Swagger UI: http://localhost:8080/swagger-ui.html

## Integração de pagamento escolhida: Juntos Se Faz

A API envia um `POST` para `https://www.juntosefaz.com.br/gateway/api/v1/payments` com os headers `Authorization: Bearer <GATEWAY_API_TOKEN>`, `Content-Type: application/json` e `User-Agent`.

### Ciclo de vida do pagamento

1. A requisição é validada e o pagamento é salvo no banco com status `PENDING`.
2. O `GatewayClient` envia a transação ao gateway.
3. O resultado atualiza o registro:
   - **Sucesso:** são salvos o `externalId`, o `pixCode` (quando houver) e o status retornado, que pode ser `APPROVED` ou `PENDING`.
   - **Falha** (erro de rede, timeout ou resposta 4xx/5xx do gateway): o status passa para `FAILED`, o motivo é gravado em `failure_reason` e a API responde `502 Bad Gateway`.

## Testes

A suíte tem testes unitários do `PaymentService` (com Mockito) e testes de integração usando H2 em memória.

```bash
# Linux e macOS
./mvnw test

# Windows (PowerShell)
.\mvnw.cmd test
```

## Uso de inteligência artificial

Usei o **Gemini CLI** como apoio durante o desenvolvimento.

**Etapas e finalidade do uso**

- **Estrutura inicial:** organização dos pacotes, `pom.xml` (Spring Boot, JPA, validação e SpringDoc) e `docker-compose.yml` com o PostgreSQL.
- **Modelagem e persistência:** entidade `Payment`, enums de domínio e `PaymentRepository`.
- **Integração com o gateway:** `GatewayClient` com `RestClient` e o tratamento de falhas de rede, timeout e erros 4xx/5xx.
- **Regras e tratamento de erros:** `PaymentService`, `GlobalExceptionHandler` com `ProblemDetail` e as anotações OpenAPI do `PaymentController`.
- **Testes e documentação:** testes com JUnit 5 e Mockito, e a redação deste README.

**Como revisei, validei e testei**

- Li e revisei o código gerado antes de incluí-lo no projeto.
- Rodei a suíte automatizada com `mvnw test`.
- Testei os fluxos de ponta a ponta pelo Swagger UI, conferindo os registros no PostgreSQL.
