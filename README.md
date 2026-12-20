# Trade Position Service

![ci](https://github.com/kushbajpai/trade-position-service/actions/workflows/ci.yml/badge.svg) ![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Flyway-336791) ![Angular](https://img.shields.io/badge/Angular-20-DD0031) ![License: MIT](https://img.shields.io/badge/License-MIT-blue)

A Spring Boot service that turns a stream of trade transactions into **net positions per security**. Trades get inserted, amended and cancelled, and those messages can arrive **out of order, twice, or concurrently**. The service always ends with the same correct positions.

![UI: transaction form, net positions and transaction log](docs/ui.png)

## The problem, in plain terms

A trading desk books **trades**: buy or sell a quantity of a security, such as 50 shares of REL. A trade isn't fixed once it's booked. It can be corrected later (a different quantity, side or even security) or cancelled. Each change arrives as a new **version** of the same trade.

A **position** is how much of each security the desk holds right now: all the buys minus all the sells, counting each trade's *latest* version only.

The hard part is that the messages come from other systems. An amendment can overtake the original booking, a retry can deliver the same message twice, and two messages can be processed at the same moment. The position must be right anyway.

## Rules

| # | Rule | Example |
|---|------|---------|
| 1 | `INSERT` is always version 1. `UPDATE` and `CANCEL` are version 2 or higher. Anything else is rejected with `422`. | `INSERT v2` → 422 |
| 2 | A trade contributes `+quantity` if `BUY`, `-quantity` if `SELL`, and nothing once cancelled. | `BUY 50 REL` → REL +50 |
| 3 | **The highest version wins.** Applying a version reverses the trade's previous contribution and adds the new one. | REL +50, then `UPDATE v2 BUY 60` → REL +60 |
| 4 | An `UPDATE` can change security, quantity or side. The old security gives the quantity back. | `UPDATE v2` from TCS to WIPRO → TCS 0, WIPRO +100 |
| 5 | A version older than the one applied is **STALE**. It is logged for audit but changes nothing. | `UPDATE v2` arrives first, then `INSERT v1` → v1 is STALE |
| 6 | The same trade ID and version twice is a **DUPLICATE**. It is ignored and answered with `200`, which makes retries safe. | Resubmitting `INSERT v1` → DUPLICATE |
| 7 | A security whose trades are all cancelled still shows, with position 0. | ITC 0 |

Because of rules 3, 5 and 6, **positions don't depend on arrival order**. The tests replay the example below in 12 random orders and always get the same answer.

### Worked example

| Trade | Ver | Security | Qty | Action | Side |
|---|---|---|---|---|---|
| 1 | 1 | REL | 50 | INSERT | BUY |
| 2 | 1 | ITC | 40 | INSERT | SELL |
| 3 | 1 | INF | 70 | INSERT | BUY |
| 1 | 2 | REL | 60 | UPDATE | BUY |
| 2 | 2 | ITC | 30 | CANCEL | BUY |
| 4 | 1 | INF | 20 | INSERT | SELL |

Result: **REL +60** (trade 1 amended to 60), **ITC 0** (trade 2 cancelled), **INF +50** (70 bought, 20 sold).

## Architecture

```mermaid
flowchart LR
  UI["Angular 20 UI"] -- "/api (proxied)" --> C["PositionController<br/>validation, RFC 7807 errors"]
  C --> S["PositionService<br/>version rules, retry on conflict"]
  S --> L["PositionLedger<br/>one DB transaction per message"]
  L --> TX[("trade_transactions<br/>append-only log,<br/>unique (trade_id, version)")]
  L --> T[("trades<br/>latest version and<br/>its contribution")]
  L --> P[("positions<br/>net quantity per security")]
```

Each message is processed in one database transaction:

1. If `(trade_id, version)` already exists, return **DUPLICATE**.
2. Lock the trade row (`SELECT ... FOR UPDATE`). If its version is newer, log the message as **STALE**.
3. Otherwise, lock the affected position rows **in security-code order**, so two amendments moving trades between the same securities can't deadlock. Then reverse the old contribution, add the new one, and log the message as **APPLIED**.

Two requests can still race on a brand-new trade or security, or on the same message. The loser hits a unique key, gets retried in a fresh transaction with a short jittered back-off, and then resolves as applied, stale or duplicate. A test fires 400 requests from 16 threads at two securities, with every message sent twice, and checks that nothing is lost or double-counted.

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/transactions` | Submit a transaction. `201` with outcome `APPLIED` or `STALE`, `200` for `DUPLICATE`, `400` invalid body, `422` rule violation |
| `GET` | `/api/positions` | Net position per security |
| `GET` | `/api/transactions` | Every transaction received, in order, with its outcome |
| `GET` | `/swagger-ui.html` | OpenAPI docs |
| `GET` | `/actuator/health`, `/actuator/prometheus` | Health probes and metrics, including `positions.transactions{outcome}` and `positions.retries` |

```bash
curl -X POST localhost:8080/api/transactions -H 'Content-Type: application/json' \
  -d '{"tradeId":1,"version":1,"securityCode":"REL","quantity":50,"action":"INSERT","side":"BUY"}'
# {"tradeId":1,"version":1,"outcome":"APPLIED"}
```

Errors are problem details:

```json
{"type":"https://github.com/kushbajpai/trade-position-service#rules","title":"Transaction breaks a business rule",
 "status":422,"detail":"INSERT must be version 1, got version 3","instance":"/api/transactions"}
```

## Run it

Full stack, with PostgreSQL:

```bash
docker compose up --build
# UI  http://localhost:4200
# API http://localhost:8080/swagger-ui.html
```

API only, with in-memory H2 and nothing to install but a JDK 21:

```bash
cd position-management && ./gradlew bootRun
```

UI dev server, which proxies `/api` to `:8080`:

```bash
cd position-management-ui && npm ci && npx ng serve
```

The schema is managed by Flyway (`src/main/resources/db/migration`), and Hibernate only validates it. The `postgres` profile switches the datasource to PostgreSQL and the logs to structured JSON (ECS).

## Tests

```bash
cd position-management && ./gradlew check     # 42 tests + JaCoCo, 80% line-coverage gate
cd position-management-ui && npx ng test --watch=false --browsers=ChromeHeadless
```

| Suite | What it covers |
|---|---|
| `TradeInstructionTest` | Version rules and signed contributions |
| `PositionRulesTest` | Every rule above against the real service and database, including 12 shuffled arrival orders |
| `ConcurrencyTest` | 16 threads, hot securities, duplicate deliveries racing each other |
| `PositionControllerTest` | `@WebMvcTest`: status codes, validation errors and problem details |
| `EndToEndTest` | HTTP through to the Flyway schema and back, plus health and OpenAPI endpoints |

Line coverage is 96% overall and 93–100% on the domain and service packages. CI runs all of this and also builds the Docker images.

## Roadmap

- Kafka ingestion: the same ledger behind a consumer, with idempotency by `(trade_id, version)` already in place
- Testcontainers so the rule suite also runs against PostgreSQL in CI

---

Built by [Kushagra Bajpai](https://kushagrabajpai.lovable.app/) · [GitHub](https://github.com/kushbajpai) · [LinkedIn](https://www.linkedin.com/in/kushbajpai/)
