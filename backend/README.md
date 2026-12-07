# PC Shop backend

Spring Boot 4.1 on Java 25 with PostgreSQL 18. It replaces the frontend's mock API one-to-one: same
URLs, same JSON, same status codes, same data in the same order. Orders are now actually stored.

How to run it together with the frontend: see the [root README](../README.md#running-it).

## API

Interactive documentation: **http://localhost:8080/swagger-ui.html** (spec at `/v3/api-docs`).

| Method | Path | Result |
| --- | --- | --- |
| `GET` | `/api/categories` | All categories, in display order |
| `GET` | `/api/products?categorySlug=` | All products, or one category's. Unknown slug → `[]` |
| `GET` | `/api/products/{id}` | One product. Unknown id → `404` |
| `POST` | `/api/orders` | Places an order → `201` with order number `DEMO-100000`, `DEMO-100001` … |
| `POST` | `/api/chat` | AI assistant: streams the answer as Server-Sent Events. See [docs/chat-assistant.md](../docs/chat-assistant.md) |

Errors are [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457)
(`application/problem+json`). Validation errors list every invalid field under `errors`.

What `POST /api/orders` does with the request:

- **Validates** it: 1–50 lines, quantity 1–10, contact and address fields, postal code
  `^\d{4,5}$`, country `de`/`at`/`ch`, payment `card`/`paypal`/`invoice`, size limits on every string
  and list. Invalid → `400`.
- **Takes catalog products from the database**: name, price and specs come from the catalog, not from
  the browser. An unknown or unavailable product → `400`.
- **Accepts configured PCs** (`config-…` ids) as sent. They only exist in the browser; verifying
  their price needs the configurator on the server, which is a later stage.
- **Calculates the totals itself**: shipping 4.99 €, free from 100 €. Totals in the request are
  ignored, and a mismatch is logged as a warning with the order id only.
- **Demo failure**: the email `fehler@beispiel.de` (any case) fails with `500` and stores nothing,
  so the frontend's error handling can be shown.
- **Rate limit**: 20 orders per minute for the whole application, then `429` with `Retry-After`.

## Architecture

Package by feature, layered inside: a small, conventional Spring application.

```
com.alexwebcoder.pcshop
├─ catalog/   CatalogController → CatalogService → Category/Product repositories
├─ order/     OrderController → OrderService (+ OrderPricing, OrderRateLimiter) → OrderRepository
└─ common/    exception handling, security, request size limit, OpenAPI, shared LocalizedText
```

- **Controllers** map HTTP only: validate the body, call one service method, return a DTO.
- **Services** hold the business logic and the transaction. They return DTOs (records), so entities
  never leave the service layer (`open-in-view` is off).
- **Features talk through services**: `order` loads products via `CatalogService`, never through the
  catalog's repositories.
- **Errors** are thrown as meaningful exceptions and turned into Problem Details in one place,
  `GlobalExceptionHandler`. Unexpected errors are logged and answered with a generic `500`.
- **The site**: the Docker image builds the Angular app and puts it into `static/`, so the same
  container serves the site and the API. `SiteConfig` answers Angular routes such as `/checkout`
  with `index.html`; missing files and unknown API paths stay errors. Without the bundled site
  (`bootRun`, plain `bootJar`) the backend is API-only and the site comes from `ng serve`.

### Data

Flyway owns the schema (`ddl-auto=validate`); migrations live in
[`src/main/resources/db/migration`](src/main/resources/db/migration).

- **Catalog** (`V1`): `category`, `product`, `product_spec` and `spec_definition`, normalized so each
  spec label exists once. Products, their specs and labels load in a fixed 4 queries thanks to batch
  fetching, however many products there are.
- **Seed** (`V2`): generated from the frontend's `mock-api.data.ts` by
  [`tools/export-mock-catalog.ts`](../tools/export-mock-catalog.ts), together with the expected API
  responses in [`src/test/resources/contract`](src/test/resources/contract). After changing the
  mocks, run `npx tsx tools/export-mock-catalog.ts` from the repository root.
- **Orders** (`V3`): `orders` and `order_line`. A line is a snapshot (name, price, specs as `jsonb`),
  so a placed order never changes when the catalog does. Order numbers come from the sequence
  `order_number_seq`, starting at 100000.

### Security

There is no login yet, so the aim is a small attack surface:

- One `SecurityFilterChain` that opens exactly the four API endpoints, Swagger and
  `/actuator/health`. Any other path under `/api` or `/actuator` is denied; reading the site
  (`GET` on anything else) is open; every other method is denied.
- Stateless: no sessions, no form login, no HTTP Basic. CSRF protection is off because there are no
  cookies a cross-site request could ride on.
- CORS is closed unless `SHOP_CORS_ALLOWEDORIGINS` lists origins.
- Request bodies over 64 KB → `413`. Error responses never contain stack traces or exception messages.
- Only bound parameters through Spring Data / JPA, no SQL built from strings.
- The Docker image runs as a non-root user. Postgres in `compose.yaml` listens on 127.0.0.1 only.

## Configuration

`application.yml` holds the local development defaults. Every setting can be overridden with an
environment variable, without rebuilding:

| Variable | Default | Meaning |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/pcshop` | Database |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | `pcshop` / `pcshop` | Local Docker only, not a secret |
| `SERVER_PORT` | `8080` | HTTP port |
| `SHOP_DEMO_FAILING_ORDER_EMAIL` | `fehler@beispiel.de` | Email that fails on purpose; empty disables it |
| `SHOP_RATE_LIMIT_ORDERS_PER_MINUTE` | `20` | Orders accepted per minute, application-wide |
| `SHOP_CORS_ALLOWEDORIGINS` | empty | Comma-separated origins allowed to call the API cross-site |
| `ANTHROPIC_API_KEY` | empty | Key for the AI chat; without it `/api/chat` answers `503` |
| `MCP_SERVER_URL` | `http://localhost:3001` | MCP server the chat gets its tools from |
| `SHOP_CHAT_REQUESTS_PER_MINUTE` / `SHOP_CHAT_REQUESTS_PER_DAY` | `10` / `1000` | Chat messages answered, application-wide |
| `SPRINGDOC_SWAGGER_UI_ENABLED` / `SPRINGDOC_API_DOCS_ENABLED` | `true` | Switch Swagger off |

## Tests

```bash
./gradlew build      # Windows: .\gradlew.bat build
```

Integration tests run against a real PostgreSQL 18 through Testcontainers, so Docker must be running.

- **Contract**: `GET /api/categories` and `/api/products` match the generated `contract/*.json`
  exactly (JSONAssert, strict: same order, no extra fields, no `null` for omitted fields).
- **Catalog**: category filter, unknown slug, 404, Flyway actually ran the migrations.
- **Orders**: stored with lines, tampered prices ignored, shipping below and from the threshold,
  unknown and unavailable products, validation errors per field, configured PCs, demo failure.
- **Security**: denied methods and paths, oversized fields and bodies, rate limit, a `500` without
  internals, no sessions.
- **Site**: Angular routes fall back to `index.html`, missing files are a 404 (against a stand-in
  `index.html` in the test resources).
- **Unit**: the totals and shipping rule (`OrderPricingTests`).
