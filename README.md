<img src="assets/icon.svg" width="64" height="64" alt="">

# Agendamento de transferências financeiras

Sistema para agendar transferências entre contas, com taxa calculada pela data da transferência
e extrato de todos os agendamentos.

- **API:** Spring Boot 2.7 + Java 11, persistência em H2 (memória).
- **Mensageria:** RabbitMQ (opcional), evento a cada transferência agendada.
- **Front-end:** Vue 3 + TypeScript + Bootstrap 5 + Vite.

## Versões e ferramentas

| Item | Versão |
| --- | --- |
| Java | 11 (testado com Azul Zulu 11.0.25) |
| Spring Boot | 2.7.18 (última linha compatível com Java 11) |
| Maven | 3.9.9 via Maven Wrapper (`mvnw`) — não precisa instalar |
| Banco | H2 em memória |
| Mensageria | RabbitMQ 3.13 (Spring AMQP), via Docker Compose |
| Testes com broker real | Testcontainers 1.20 |
| Testes da API | JUnit 5, AssertJ, MockMvc |
| Node.js | 18+ (testado com 22) |
| Vue | 3.5, Composition API com `<script setup>` |
| Bootstrap | 5.3 (tema via Sass) |
| Vite | 5.4 |
| Testes do front | Vitest + Vue Test Utils |

## Como subir

Pré-requisitos: JDK 11 no `JAVA_HOME` e Node.js 18+.

### 1. API (porta 8080)

```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Console do H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:transfers`, usuário `sa`, sem senha).

### 2. Front-end (porta 5173)

```bash
cd frontend
npm install
npm run dev
```

Abra http://localhost:5173.
O Vite repassa `/api` para `http://localhost:8080`.
Se a API estiver em outra porta, defina `API_URL`
(ex.: `API_URL=http://localhost:8081 npm run dev`
e suba a API com `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`).

### 3. RabbitMQ (opcional)

Sem RabbitMQ a aplicação funciona igual; só **não** publica eventos.
Para ligar, com o Docker rodando:

```bash
docker compose up -d                                              # broker + painel
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=rabbitmq
```

Painel do RabbitMQ: http://localhost:15672 (usuário `guest`, senha `guest`).
A cada agendamento, o log mostra `Evento publicado` e, logo depois, `Notificação: transferência ...`.

### Testes

```bash
cd backend && ./mvnw test     # 24 testes: regra de taxa, API, publicação e RabbitMQ real
cd frontend && npm test       # 7 testes: formatação e formulário
```

O teste com RabbitMQ real usa Testcontainers e é pulado quando não há Docker.

## API

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/api/transfers` | Agenda uma transferência. Retorna `201` com a taxa calculada. |
| `GET` | `/api/transfers` | Extrato: todos os agendamentos, mais recentes primeiro. |
| `GET` | `/api/transfers/fee?amount=&transferDate=` | Prévia da taxa, sem gravar. |

Exemplo:

```bash
curl -X POST localhost:8080/api/transfers -H 'Content-Type: application/json' \
  -d '{"sourceAccount":"1234567890","destinationAccount":"0987654321","amount":1000,"transferDate":"2027-01-05"}'
```

Erros seguem um formato único:

```json
{ "status": 422, "message": "Não há taxa aplicável ...", "fieldErrors": {} }
```

- `400`: campo inválido (conta sem 10 dígitos, valor ≤ 0, data ausente). `fieldErrors` diz qual.
- `422`: regra de negócio violada (sem taxa aplicável, origem igual ao destino). Nada é gravado.

## Regra de taxa

Dias = dias corridos entre a data de agendamento (hoje) e a data da transferência.
Taxa = valor fixo + percentual sobre o valor transferido, arredondada em centavos.

| Dias | Fixo | Percentual |
| --- | --- | --- |
| 0 | R$ 3,00 | 2,5% |
| 1 a 10 | R$ 12,00 | 0,0% |
| 11 a 20 | R$ 0,00 | 8,2% |
| 21 a 30 | R$ 0,00 | 6,9% |
| 31 a 40 | R$ 0,00 | 4,7% |
| 41 a 50 | R$ 0,00 | 1,7% |

Data no passado ou a mais de 50 dias: **sem taxa aplicável**.
A API responde `422` e o front mostra um alerta; a transferência **não** é agendada.

## Decisões arquiteturais

**Camadas no backend** (`com.tokiomarine.transfers`):

- `domain`: entidade `Transfer`, tabela `FeeRange` e `FeeCalculator`. Sem dependência de HTTP.
- `application`: `TransferService` orquestra o caso de uso (valida, calcula taxa, grava).
- `infrastructure`: repositório Spring Data JPA e o `Clock`.
- `web`: controller, DTOs de entrada/saída e `ApiExceptionHandler`.
- `messaging`: topologia do RabbitMQ, publicador e consumidor de exemplo.

**Por quê:**

1. **Tabela de taxas como `enum`.**
   Cada faixa é um dado, **não** um `if`.
   Adicionar ou mudar uma faixa é mudar uma linha.
2. **`BigDecimal` com escala 2 e `HALF_EVEN`** para dinheiro.
   `double` perderia centavos.
3. **"Hoje" vem de um `Clock` injetado** com fuso `America/Sao_Paulo` (configurável em `app.time-zone`).
   Os testes fixam a data, então **não** quebram com o passar dos dias.
4. **A taxa é calculada só no backend.**
   O front pede a prévia em `/api/transfers/fee`,
     então a regra existe em um lugar só.
5. **DTOs separados da entidade.**
   A API **não** expõe o modelo JPA, e a validação de entrada (Bean Validation) fica na borda.
6. **Erros centralizados** em `@RestControllerAdvice`, com status corretos (400 x 422) e mensagens em português.
7. **Front com Bootstrap 5.**
   2 componentes (`TransferForm`, `TransferStatement`) com grid, formulário, alertas e tabela do Bootstrap.
   O tema é feito sobrescrevendo as variáveis Sass em `frontend/src/styles/main.scss`, sem brigar com o CSS do framework.
   Visual inspirado em [marketing-skills.com](https://marketing-skills.com/): tema escuro, verde de destaque,
     fontes Barlow, Bitcount Prop Single e IBM Plex Mono (Google Fonts) e o formulário em formato de terminal.
   Validação no cliente para feedback imediato; o servidor continua sendo a fonte da verdade.
8. **Mensageria desacoplada do caso de uso.**
   O `TransferService` só publica um `TransferScheduledEvent` interno do Spring
     e **não** conhece o RabbitMQ.
   O `TransferEventPublisher` envia ao RabbitMQ **só** depois do commit (`@TransactionalEventListener`),
     então nunca sai mensagem de uma transferência que não foi gravada.
   Se o broker cair, o agendamento continua valendo e a falha vai para o log.
   Fila `transfers.scheduled` com dead-letter `transfers.scheduled.dlq`: mensagem que falha 3 vezes **não** volta para a fila para sempre.
   O consumidor `TransferScheduledListener` simula uma notificação ao cliente.
   Tudo atrás de `app.messaging.enabled` (perfil `rabbitmq`), para o projeto subir sem Docker.
9. **Proxy do Vite** para `/api`: sem CORS e sem URL fixa no código do front.

**Premissas assumidas:**

- Conta de origem e destino iguais é recusado.
- O valor aceita até 2 casas decimais.
- O extrato lista todos os agendamentos, ordenados pela data de agendamento (mais recente primeiro).
