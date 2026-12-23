<img src="assets/icon.svg" width="64" height="64" alt="">

# Agendamento de transferências financeiras

Agenda transferências entre contas, calcula a taxa pelo número de dias até a transferência
e mostra o extrato de todos os agendamentos.

- **Back-end:** Java 11, Spring Boot 2.7, H2 em memória
- **Front-end:** Vue 3, TypeScript, Bootstrap 5
- **Mensageria (opcional):** RabbitMQ

[Como subir](#como-subir) ·
[Regra de taxa](#regra-de-taxa) ·
[API](#api) ·
[Arquitetura](#arquitetura) ·
[Decisões](#decisões) ·
[Onde eu melhoraria](#onde-eu-melhoraria) ·
[Versões](#versões-e-ferramentas)

<img src="docs/tela.png" alt="Tela com o formulário de agendamento à esquerda e o extrato com as taxas à direita">

## Como subir

### Com Docker (recomendado)

```bash
docker compose up --build
```

| Endereço | O que é |
| --- | --- |
| http://localhost:3000 | Tela |
| http://localhost:3000/api/transfers | API |
| http://localhost:3000/h2-console | Banco (JDBC URL `jdbc:h2:mem:transfers`, usuário `sa`, sem senha) |
| http://localhost:15672 | Painel do RabbitMQ (usuário e senha `guest`) |

A porta da tela muda com `WEB_PORT`. Os eventos aparecem em `docker compose logs -f api`.

### Sem Docker

Pré-requisitos: JDK 11 e Node.js 18+.

```bash
# terminal 1: API em http://localhost:8080
cd backend
./mvnw spring-boot:run         # Windows: .\mvnw.cmd spring-boot:run

# terminal 2: tela em http://localhost:5173
cd frontend
npm install
npm run dev
```

Nesse modo o RabbitMQ vem desligado. Variáveis de ambiente:

| Variável | Onde | Para quê |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE=rabbitmq` | API | Ligar o RabbitMQ (antes, suba o broker: `docker compose up -d rabbitmq`) |
| `SERVER_PORT=8081` | API | Trocar a porta |
| `API_URL=http://localhost:8081` | Front-end | Apontar para a nova porta da API |

### Testes

```bash
cd backend && ./mvnw test      # RabbitMessagingTest precisa do Docker
cd frontend && npm test
```

## Regra de taxa

Taxa = valor fixo + percentual sobre o valor transferido.
Os dias são corridos, da data de agendamento (hoje) até a data da transferência.

| Dias | Fixo | Percentual |
| --- | ---: | ---: |
| 0 | R$ 3,00 | 2,5% |
| 1 a 10 | R$ 12,00 | 0,0% |
| 11 a 20 | R$ 0,00 | 8,2% |
| 21 a 30 | R$ 0,00 | 6,9% |
| 31 a 40 | R$ 0,00 | 4,7% |
| 41 a 50 | R$ 0,00 | 1,7% |

Exemplo: R$ 1.000,00 para hoje custa R$ 3,00 + R$ 25,00 = **R$ 28,00**.

Data no passado ou a mais de 50 dias não tem taxa aplicável:
a API responde `422`, a tela mostra um alerta e nada é gravado.

## API

| Método | Rota | O que faz |
| --- | --- | --- |
| `POST` | `/api/transfers` | Agenda e devolve `201` com a taxa calculada |
| `GET` | `/api/transfers` | Lista todos os agendamentos, do mais recente para o mais antigo |
| `GET` | `/api/transfers/fee?amount=1000&transferDate=2027-01-05` | Calcula a taxa sem gravar |

Corpo do `POST` (use uma data entre hoje e 50 dias à frente):

```json
{
  "sourceAccount": "1234567890",
  "destinationAccount": "0987654321",
  "amount": 1000.00,
  "transferDate": "2027-01-05"
}
```

Todo erro sai no mesmo formato:

```json
{ "status": 400, "message": "Dados inválidos.", "fieldErrors": { "amount": "deve ser maior que zero" } }
```

- `400`: campo inválido, como conta sem 10 dígitos ou valor zero.
- `422`: requisição válida que quebra uma regra, como data sem taxa ou contas iguais.

## Arquitetura

<img src="docs/arquitetura-atual.png" width="640" alt="Arquitetura em camadas: web chama application, que usa domain e infrastructure; o evento interno chega a messaging, que envia ao RabbitMQ">

| Pacote | Responsabilidade |
| --- | --- |
| `web` | Controller, DTOs, validação de entrada e tradução de erros |
| `application` | `TransferService`: valida, calcula, grava e emite o evento |
| `domain` | `Transfer`, tabela de taxas (`FeeRange`) e cálculo (`FeeCalculator`) |
| `infrastructure` | Repositório Spring Data JPA e relógio (`Clock`) |
| `messaging` | Filas, publicador e consumidor de exemplo |

No front-end (Composition API), `App.vue` guarda o extrato e a prévia da taxa fica em `composables/useFeePreview`.

<details>
<summary><strong>Como ficaria em hexagonal</strong></summary>

<img src="docs/arquitetura-hexagonal.png" alt="Versão hexagonal: controller e adaptadores de banco e mensageria em volta de um núcleo que só conhece portas">

O serviço dependeria só de interfaces, e `Transfer` deixaria de ter anotações do JPA.

</details>

Fonte dos desenhos: [`docs/arquitetura.excalidraw`](docs/arquitetura.excalidraw).

## Decisões

### Regra de negócio

| Decisão | Motivo | O que me faria mudar |
| --- | --- | --- |
| Faixas de taxa em um `enum` | A fórmula é a mesma e só os números mudam; evita uma cadeia de `if` | Taxas alteradas sem deploy iriam para o banco |
| Taxa arredondada com `HALF_EVEN` | `HALF_EVEN` não puxa os empates sempre para cima | Uma regra de arredondamento definida pelo negócio |
| Taxa gravada na transferência | Mudar a tabela não altera agendamentos antigos | Uma regra que mande recalcular na data da transferência |
| "Hoje" é sempre a data de São Paulo (`Clock` injetado na API) | O resultado não depende do fuso do servidor, e o teste fixa a data | Clientes em fusos diferentes |

### Estrutura

| Decisão | Motivo | O que me faria mudar |
| --- | --- | --- |
| Camadas, e não hexagonal completo | Há uma entidade e três endpoints; portas e mapeadores trariam mais código que benefício | Mais integrações ou outra forma de persistência |
| Taxa calculada só no back-end | A tela pede a prévia à API, então a regra existe em um lugar só | Necessidade de simular sem conexão |
| RabbitMQ opcional | A API também roda sem Docker, e o serviço não conhece o broker | Um consumidor real tornaria o broker obrigatório |
| Evento enviado depois do commit, em segundo plano | Não sai mensagem de uma transferência que não foi gravada, e a queda do broker não atrasa a resposta | Se perder evento for inaceitável: outbox |

### Premissas

- Conta tem exatamente 10 dígitos numéricos.
- Origem e destino iguais são recusados.
- O valor mínimo é R$ 0,01, com até 2 casas decimais.
- A taxa é mostrada à parte; não é somada nem descontada do valor.
- O extrato é ordenado pela data de agendamento.

## Onde eu melhoraria

### No código

1. **Interface de repositório em `application`.** Hoje o serviço importa o `JpaRepository` direto.
2. **Testes de ponta a ponta no navegador** (Playwright). Hoje a tela é testada com a API simulada.
3. **Confirmação de entrega do RabbitMQ** (publisher confirms). O log diz que o evento foi enviado, não que foi recebido.

### Para ir a produção

1. **Banco persistente** (PostgreSQL) com migrações versionadas (Flyway).
2. **Autenticação e autorização**, com cada cliente vendo só as próprias transferências.
3. **Idempotência no `POST`**, para um reenvio não duplicar o agendamento.
4. **Outbox** para eventos. Hoje, se o broker cair, o agendamento vale, mas o evento se perde.
5. **Paginação no extrato, CI e métricas.**

O sistema registra o agendamento, mas não executa a transferência na data marcada: isso ficou fora do escopo.

## Versões e ferramentas

| Item | Versão |
| --- | --- |
| Java | 11 |
| Spring Boot | 2.7.18 |
| Maven | 3.9.9, via wrapper |
| RabbitMQ | 3.13 |
| Testes do back-end | JUnit 5, AssertJ, MockMvc e Testcontainers 1.20 |
| Node.js | 18+ |
| Vue | 3.5 |
| TypeScript | 5.6 |
| Bootstrap | 5.3 |
| Vite | 5.4 |
| Testes do front-end | Vitest 2.1 e Vue Test Utils |
