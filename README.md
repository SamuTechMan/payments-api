# API de Pagamentos — Desafio Técnico Back-end Júnior

## 1. Sobre o Projeto
Esta aplicação é uma API REST desenvolvida em **Java 21** e **Spring Boot 4.2.0** para o gerenciamento, persistência e consulta de transações de pagamento. O sistema atua de forma segura e integrada com o gateway de pagamentos externo **Juntos Se Faz** (ambiente de *Staging*), salvando todas as operações em um banco de dados **PostgreSQL 19** executado via Docker.

---

## 2. Tecnologias Utilizadas e Arquitetura

### Stack Tecnológica
- **Linguagem / Framework:** Java 21 + Spring Boot 4.2.0 (`spring-boot-starter-webmvc`)
- **Gerenciador de Dependências:** Apache Maven via Wrapper (`mvnw` / `mvnw.cmd`)
- **Persistência:** Spring Data JPA + Hibernate + PostgreSQL 19 (H2 Database em memória para testes)
- **Validação:** Jakarta Validation (`spring-boot-starter-validation`)
- **Documentação:** SpringDoc OpenAPI 3 / Swagger UI (`springdoc-openapi-starter-webmvc-ui` v3.2.1)
- **Cliente HTTP:** `RestClient` nativo do Spring
- **Utilitários:** Lombok + Spring Boot Actuator

### Organização de Pacotes (`com.payments.api`)
- `controller/`: Endpoints REST que recebem as requisições, validam os DTOs (`@Valid`) e retornam as respostas.
- `dto/`: Objetos de transferência de dados (`request` e `response`), separando os contratos da API das entidades de banco.
- `service/`: Regras de negócio, controle de estados das transações e orquestração com o gateway.
- `client/`: Camada de integração HTTP isolada com a API Juntos Se Faz.
- `model/`: Entidades JPA (`Payment`) e Enums de domínio (`PaymentStatus`, `PaymentMethod`).
- `repository/`: Interfaces `JpaRepository` para comunicação com o banco de dados.
- `exception/`: Tratamento centralizado de erros com `@RestControllerAdvice` utilizando `ProblemDetail` (RFC 7807).
- `config/`: Configurações de beans do Spring (ex.: cliente HTTP autenticado).

---

## 3. Como Executar do Zero

### Pré-requisitos
- **Java 21** instalado.
- **Docker Desktop / Docker Compose** configurado e rodando.

### Passo a Passo
1. **Clone o repositório e acesse a pasta do projeto.**

2. **Configure o arquivo `.env`:**
   Copie o arquivo de exemplo e preencha suas credenciais:
   ```bash
   cp .env.example .env
   ```
   No arquivo `.env`, insira seu `GATEWAY_API_TOKEN` fornecido pelo Juntos Se Faz. O Spring Boot carregará essa configuração automaticamente da raiz do projeto.

3. **Suba o banco de dados via Docker:**
   ```bash
   docker compose up -d
   ```
   *(O PostgreSQL 19 será iniciado na porta `5433` mapeada para a porta interna `5432`).*

4. **Execute a aplicação:**
   - No **Windows (PowerShell)**:
     ```bash
     .\mvnw.cmd spring-boot:run
     ```
   - No **Linux / macOS**:
     ```bash
     ./mvnw spring-boot:run
     ```
   *(As tabelas do banco serão criadas ou atualizadas automaticamente pelo Hibernate).*

5. **Valide o funcionamento:**
   - Acesse o Swagger UI no navegador: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
   - Exemplo de requisição via **cURL** para criar um pagamento:
     ```bash
     curl -X POST "http://localhost:8080/api/payments" ^
          -H "Content-Type: application/json" ^
          -d "{\"amount\": 149.90, \"currency\": \"BRL\", \"method\": \"PIX\"}"
     ```

---

## 4. Variáveis de Ambiente (`.env.example`)
O projeto utiliza um arquivo `.env` para isolar dados sensíveis. O template padrão (`.env.example`) contém:

```env
# Configuração do PostgreSQL
DB_URL=jdbc:postgresql://localhost:5433/payments_db
DB_USER=postgres
DB_PASSWORD=postgres

# Configuração do Gateway Juntos Se Faz (Staging)
GATEWAY_API_URL=https://www.juntosefaz.com.br/gateway/api/v1/payments
GATEWAY_API_TOKEN=seu_token_de_staging_aqui
```
> *Nota: O arquivo `.env` está listado no `.gitignore` e nunca deve ser commitado.*

---

## 5. Integração com o Gateway e Ciclo de Estados
- **Endpoint do Gateway:** `POST https://www.juntosefaz.com.br/gateway/api/v1/payments`
- **Autenticação:** Header `Authorization: Bearer <GATEWAY_API_TOKEN>`
- **Ciclo de Vida:**
  1. O pagamento entra como `PENDING` e é persistido localmente no banco de dados.
  2. O `GatewayClient` aciona a API externa.
  3. Em caso de sucesso, o registro é atualizado com o ID externo (`externalId`), código Pix e status mapeado.
  4. Em caso de falha de rede, timeout ou erro 4xx/5xx no gateway, o pagamento é marcado como `FAILED`, o motivo é registrado em `failure_reason`, e a API retorna o status **`502 Bad Gateway`**.

---

## 6. Endpoints e Testes

### Principais Endpoints (Swagger UI)
- `POST /api/payments` — Cria nova transação (`201 Created`, `400`, `422`, `502`)
- `GET /api/payments/{id}` — Consulta pagamento por UUID (`200 OK`, `404 Not Found`)
- `GET /api/payments` — Lista transações cadastradas (`200 OK`)

### Executando os Testes Automatizados
O projeto conta com testes unitários (Mockito) e testes de integração com banco H2 em memória:
- No **Windows (PowerShell)**:
  ```bash
  .\mvnw.cmd test
  ```
- No **Linux / macOS**:
  ```bash
  ./mvnw test
  ```

---

## 7. Decisões Técnicas e Próximos Passos
- **Persistência Prévia:** Optou-se por salvar a transação com status `PENDING` antes de realizar a chamada HTTP ao gateway. Isso garante rastreabilidade e auditoria caso ocorra queda de conexão durante o processamento externo.
- **Padronização de Erros:** Utilização de `ProblemDetail` (RFC 7807) para retornar mensagens de erro claras, consistentes e estruturadas em todas as exceções da API.
- **Próximos Passos (Evoluções Futuras):**
  - Implementação de chave de idempotência (`Idempotency-Key`) para evitar cobranças duplicadas.
  - Mecanismo de retentativa automática (*retry*) com backoff exponencial para falhas temporárias de rede.
  - Suporte a Webhooks para notificação assíncrona de atualização de status de pagamento.

---

## 8. Transparência no Uso de Inteligência Artificial
Este projeto foi desenvolvido com o suporte do **Gemini CLI** atuando como par de programação (*pair programming*). A IA auxiliou na estruturação inicial dos pacotes, criação das entidades JPA, implementação do cliente HTTP resiliente com `RestClient`, padronização do tratamento de exceções e redação da documentação. 

Todo o código gerado foi minuciosamente revisado, ajustado e validado pelo desenvolvedor através de testes automatizados e testes manuais de ponta a ponta no Swagger UI e PostgreSQL, garantindo total domínio e autoria técnica da solução.
