# API de Pagamentos — Desafio Técnico Back-end Júnior

## 1. Nome, Descrição e Objetivo do Projeto
Esta aplicação consiste em uma **API REST de Pagamentos** desenvolvida em **Java 21** com **Spring Boot 4.2.0** para criação, persistência, controle de estados e consulta de transações de pagamento (contexto de pedidos, cobranças e e-commerce). A API integra-se de forma resiliente com o gateway de pagamento externo **Juntos Se Faz** em ambiente de **Staging** e persiste todas as transações em um banco de dados **PostgreSQL 19** executado via Docker.

---

## 2. Tecnologias e Arquitetura

### Stack Tecnológica Real
- **Linguagem / Framework:** Java 21 + Spring Boot 4.2.0 (`spring-boot-starter-webmvc`)
- **Gerenciador de Dependências & Build:** Apache Maven através do Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Persistência:** Spring Data JPA + Hibernate + PostgreSQL 19 (com H2 Database em memória para testes automatizados)
- **Validação de Entrada:** Jakarta Validation (`spring-boot-starter-validation`)
- **Documentação da API:** SpringDoc OpenAPI 3 / Swagger UI (`springdoc-openapi-starter-webmvc-ui` v3.2.1)
- **Cliente HTTP Externo:** `RestClient` nativo do Spring
- **Utilitários & Monitoramento:** Lombok + Spring Boot Actuator

### Arquitetura e Organização em Camadas (`com.payments.api`)
O projeto segue uma arquitetura em camadas limpa e bem delimitada:
- `controller/`: Camada de apresentação REST. Recebe as requisições, aplica validações de DTO (@Valid) e retorna `ResponseEntity`.
- `dto/`: Objetos de transferência de dados (`request` e `response`), desacoplando as entidades JPA do contrato externo da API.
- `service/`: Camada de negócio. Centraliza as regras de domínio, controle do ciclo de vida das transações e orquestração com o gateway externo.
- `client/`: Integração HTTP isolada com a API do Juntos Se Faz utilizando o `RestClient`.
- `model/`: Entidades JPA mapeadas para o banco de dados (`Payment`) e Enums de domínio (`PaymentStatus`, `PaymentMethod`).
- `repository/`: Interfaces `JpaRepository` para comunicação transacional com o banco de dados.
- `exception/`: Exceções de negócio e integração (`PaymentNotFoundException`, `GatewayException`) e tratamento global com `@RestControllerAdvice` gerando respostas padronizadas via `ProblemDetail` (RFC 7807).
- `config/`: Classes de configuração do Spring (ex.: `RestClientConfig`, Beans utilitários).

---

## 3. Como Executar do Zero (Passo a Passo Reproduzível)

### Pré-requisitos
- **Java 21** instalado na máquina.
- **Docker Desktop / Docker Compose** (para executar o container do PostgreSQL).
*(Nota: Não é necessário ter o Maven instalado globalmente, pois o projeto inclui o Maven Wrapper `mvnw` e `mvnw.cmd`).*

### Passo a Passo Exato
1. **Clonar o Repositório e Acessar a Pasta:**
   Abra seu terminal na pasta raiz do projeto clonado.

2. **Configurar o Arquivo `.env`:**
   Crie o arquivo `.env` na raiz do projeto utilizando o `.env.example` como modelo:
   ```bash
   cp .env.example .env
   ```
   Abra o arquivo `.env` e preencha a variável `GATEWAY_API_TOKEN` com o seu token válido de Staging fornecido pela Juntos Se Faz (ajuste `DB_PASSWORD` se desejar alterar a senha padrão do PostgreSQL). O Spring Boot carregará automaticamente o arquivo `.env` da raiz graças à propriedade `spring.config.import=optional:file:.env[.properties]`.

3. **Subir o Banco de Dados PostgreSQL via Docker:**
   Execute o Docker Compose para subir o container do PostgreSQL mapeado na porta `5433:5432`:
   ```bash
   docker compose up -d
   ```
   *Para verificar se o container está rodando:* `docker ps`.

4. **Executar a Aplicação Spring Boot:**
   Utilize o Maven Wrapper para iniciar a aplicação:
   - No **Windows (PowerShell)**:
     ```bash
     .\mvnw.cmd spring-boot:run
     ```
   - No **Linux / macOS**:
     ```bash
     ./mvnw spring-boot:run
     ```
   *(O Hibernate criará e atualizará automaticamente as tabelas necessárias no banco de dados através da propriedade `spring.jpa.hibernate.ddl-auto=update`).*

5. **Validar o Funcionamento da API:**
   - **Swagger UI (Navegador):** Abra [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) para visualizar e interagir com todos os endpoints.
   - **Exemplo via cURL (Criar Pagamento):**
     ```bash
     curl -X POST "http://localhost:8080/api/payments" ^
          -H "Content-Type: application/json" ^
          -d "{\"amount\": 149.90, \"currency\": \"BRL\", \"method\": \"PIX\"}"
     ```
   - **Exemplo via cURL (Consultar por ID):**
     ```bash
     curl "http://localhost:8080/api/payments/{UUID_DO_PAGAMENTO}"
     ```
   - **Exemplo via cURL (Listar Pagamentos):**
     ```bash
     curl "http://localhost:8080/api/payments"
     ```

---

## 4. Variáveis de Ambiente (`.env.example`)
O projeto protege credenciais e URLs sensíveis utilizando variáveis de ambiente. Abaixo está o conteúdo padrão do `.env.example`:

```env
# Configuração do PostgreSQL
DB_URL=jdbc:postgresql://localhost:5433/payments_db
DB_USER=postgres
DB_PASSWORD=postgres

# Configuração do Gateway Juntos Se Faz (Staging)
GATEWAY_API_URL=https://www.juntosefaz.com.br/gateway/api/v1/payments
GATEWAY_API_TOKEN=seu_token_de_staging_aqui
```
> **Aviso de Segurança:** NUNCA commite o arquivo `.env` contendo credenciais reais ou tokens de acesso. O arquivo `.env` já está devidamente ignorado no `.gitignore`.

---

## 5. Integração com o Gateway Juntos Se Faz e Ciclo de Estados

- **Endpoint de Staging Integrado:** `POST https://www.juntosefaz.com.br/gateway/api/v1/payments`
- **Headers Enviados:** `Authorization: Bearer <GATEWAY_API_TOKEN>`, `Content-Type: application/json`, e `User-Agent`.
- **Ciclo de Vida da Transação:**
  1. **PENDING (Inicial):** A requisição do cliente é validada e um registro é salvo localmente no PostgreSQL com status `PENDING`.
  2. **Chamada Externa:** O `GatewayClient` envia a transação para o gateway Juntos Se Faz.
  3. **Atualização de Status:**
     - Se aprovada/processada com sucesso pelo gateway, o registro local é atualizado com o ID externo (`externalId`), código Pix opcional (`pixCode`) e status mapeado (`APPROVED` ou `PENDING`).
     - Se ocorrer erro de rede, timeout, ou resposta HTTP 4xx/5xx do gateway, o pagamento é marcado como `FAILED`, o motivo do erro é persistido em `failure_reason`, e a API retorna uma resposta padronizada com status HTTP **`502 Bad Gateway`**.

---

## 6. Swagger UI / OpenAPI e Testes Automatizados

### Documentação OpenAPI / Swagger
- **URL Interativa:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **Endpoints Disponíveis e Códigos HTTP Esperados:**
  - `POST /api/payments` — Criação de pagamento (`201 Created`, `400 Bad Request`, `422 Unprocessable Entity`, `502 Bad Gateway`)
  - `GET /api/payments/{id}` — Consulta por ID (`200 OK`, `404 Not Found`)
  - `GET /api/payments` — Listagem com filtros opcionais (`200 OK`)

### Como Executar os Testes Automatizados
O projeto possui testes unitários (Mockito para o `PaymentService`) e testes de integração de contexto (com banco H2 em memória). Para rodar a suíte de testes:
- No **Windows (PowerShell)**:
  ```bash
  .\mvnw.cmd test
  ```
- No **Linux / macOS**:
  ```bash
  ./mvnw test
  ```

---

## 7. Utilização de Inteligência Artificial (Transparência)
Este projeto foi desenvolvido com o suporte do **Gemini CLI** (assistente Gemini) atuando como par de programação (*pair programming*).

- **Ferramenta Utilizada:** Gemini CLI v0.x / Gemini AI.
- **Etapas de Apoio da IA:**
  1. **Arquitetura e Configuração:** Definição da estrutura de pacotes limpa, configuração do `pom.xml` (Spring Boot 4.2.0, Spring Data JPA, Jakarta Validation, SpringDoc OpenAPI) e estruturação do `docker-compose.yml` com PostgreSQL 19.
  2. **Modelagem e Persistência:** Criação da entidade JPA `Payment`, enums de domínio e repositório `PaymentRepository`.
  3. **Cliente HTTP e Resiliência:** Implementação da integração com o gateway Juntos Se Faz via `RestClient` no `GatewayClient` e tratamento de falhas.
  4. **Serviços, Tratamento de Erros e Swagger:** Desenvolvimento das regras em `PaymentService`, tratamento global de exceções com `ProblemDetail` (RFC 7807) no `GlobalExceptionHandler` e adição de anotações OpenAPI no `PaymentController`.
  5. **Testes e Documentação:** Implementação de testes automatizados com JUnit 5 / Mockito e redação da documentação em português.
- **Validação e Revisão Humana:** Todo o código gerado foi rigorosamente inspecionado, testado, validado linha por linha e submetido a testes automatizados (`mvnw test`) e testes manuais de ponta a ponta no Swagger UI e PostgreSQL para garantir total conformidade com os requisitos do desafio técnico.

---

## 8. Verificação do `.gitignore` e Ajustes no `.env.example`
- O arquivo `.env` e diretórios de build (`target/`, `.idea/`, `.vscode/`, etc.) estão devidamente cobertos pelo `.gitignore`.
- O arquivo `.env.example` foi revisado e ajustado para garantir que não contenha formatações Markdown incorretas nos links, estando 100% coerente com o `docker-compose.yml` (porta `5433`) e com o `application.properties`.
