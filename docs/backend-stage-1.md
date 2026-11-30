# PC Shop backend, stage 1: a real backend instead of the mocks

Task brief for an agentic Claude Code session. Written on 2026-11-30 from a design discussion with the project owner and from the code of `alex-web-coder/portfolio-pc-shop` (commit `f8a52e0`).

---

## 0. How to use this document

- You are working in a **new** repository: a copy of the `portfolio-pc-shop` frontend with its full history, frontend at the repo root. The old repository is not touched. Its frontend-only build stays live on GitHub Pages as the public demo.
- The work is split into step 0 (restructuring) and three backend steps (section 12). After each step all tests must be green, then commit, write a short report and **stop**. Move on only when the user says so.
- Step 0 moves the frontend into `frontend/`. From then on, frontend paths in this document (`src/app/...`, `angular.json`, `package.json`, `app.config.ts` …) are relative to `frontend/`.
- The user is an experienced Java developer. He will read every line and must be able to explain it in a job interview as his own. So: standard Spring idioms over clever ones, no extra architecture, no dependencies beyond the list.
- This is a public portfolio repository. Everything in it is in English: code, comments, commit messages, README and this document.
- If this document contradicts the actual code, stop and ask. Do not guess.

---

## 1. Goal and scope

**Goal:** the frontend runs against a real Spring Boot + PostgreSQL backend instead of `src/app/interceptors/mock-api.interceptor.ts`. For a visitor nothing changes, except that orders are now actually stored.

**Principle: one-to-one.** Same URLs, same JSON shapes, same status codes, same data, same element order. No new features.

### In scope

- The 4 endpoints the interceptor serves today (section 4).
- PostgreSQL with a Flyway-managed schema and the catalog migrated from `mock-api.data.ts`.
- Orders persisted to the database.
- Swagger UI with proper, human-readable endpoint documentation.
- Tests, Docker Compose for local runs, a Dockerfile, CI.

### Stays in the browser (as today, do not touch)

Several things that look "server-side" are implemented client-side in the frontend. In stage 1 they stay that way:

| Feature | Where it lives today |
|---|---|
| Search and autocomplete | `SearchService` loads all products via `GET /api/products` and filters client-side. There is no search endpoint and we do not add one. |
| Cart | `CartService`, localStorage |
| Product comparison | `CompareService` |
| Configurator and compatibility check | `pc-compatibility.ts`. Configured PCs are kept in `PcConfigurationStore` (localStorage) as synthetic products with ids `config-…`. |
| Demo profile | `ProfileService`, localStorage. One shared demo user without login, not moved to the database. |
| Order history on the profile page | `OrderService` stores the server's response in localStorage. No "my orders" endpoint: without login it makes no sense. |

### Out of scope (do not add, not even "while you're at it")

Login and users, admin UI, server-side search, server-side cart, moving the configurator to the server, caching, message brokers, AI features, cloud deployment, any change to frontend design or logic beyond section 6.

---

## 2. Stack

| What | Choice |
|---|---|
| Language | Java 25 (LTS) |
| Framework | Spring Boot **4.1.x**, latest patch of the 4.1 line. 4.2.0 came out on 2026-11-19 and has no patch releases yet; upgrading is a separate task later. Check the exact version on start.spring.io. |
| Build | **Gradle** (Kotlin DSL, `build.gradle.kts`) with the Gradle Wrapper. Not Maven. |
| Database | PostgreSQL 18 in Docker |
| Migrations | Flyway |

**Dependencies, and only these:**

- Spring Web MVC
- Spring Data JPA (Hibernate)
- PostgreSQL JDBC driver
- Flyway (+ `flyway-database-postgresql`)
- Validation (Bean Validation)
- springdoc-openapi, the line compatible with Boot 4 (Swagger UI)
- Spring Boot Actuator
- Spring Boot DevTools (`developmentOnly`)
- Spring Security (section 9)
- Bucket4j core, for the order rate limit (section 9)
- Tests: Spring Boot Test, Spring Security Test, Testcontainers (PostgreSQL), JSONAssert (part of the test starter)

No Lombok: DTOs are Java records. No MapStruct: there is little mapping, write it by hand.

> **Boot 4 gotcha:** auto-configuration is split into modules. Flyway needs `spring-boot-starter-flyway`, not just `flyway-core`, otherwise migrations silently don't run. The same applies to test slices. Take dependencies the way Initializr generates them, and verify in a test that the migrations actually ran.

---

## 3. Repository layout and architecture

The root holds only what concerns the whole project. Each application lives in its own folder:

```
/
├─ frontend/                   Angular app, moved here in step 0 with full history
│  ├─ src/, public/, angular.json, package.json, package-lock.json, tsconfig*.json
│  ├─ .nvmrc, .prettierrc, .gitignore, .vscode/
│  ├─ proxy.conf.json          Angular dev proxy: /api → localhost:8080
│  └─ README.md                the former root README: frontend details and screenshots
├─ backend/                    Spring Boot project
│  ├─ build.gradle.kts, settings.gradle.kts, gradlew, gradle/
│  ├─ .gitignore, .gitattributes, Dockerfile
│  ├─ README.md                backend details: architecture, API, configuration
│  └─ src/main/java/com/alexwebcoder/pcshop/
│     ├─ catalog/              categories and products
│     ├─ order/                orders
│     └─ common/               error handling, security, OpenAPI config
├─ tools/
│  └─ export-mock-catalog.ts   exports the mocks to SQL and JSON (section 5)
├─ docs/
│  ├─ mvp.md, screenshots/     unchanged
│  └─ backend-stage-1.md       this document
├─ .github/workflows/ci.yml    one job per application
├─ compose.yaml                Postgres (+ backend behind a profile)
├─ .editorconfig               shared by both applications
├─ .gitignore                  repo-wide only (IDE and OS files)
└─ README.md                   project overview: what it is, how to run everything, links
```

- Group and base package: `com.alexwebcoder.pcshop`. The owner's real name must not appear anywhere in code or metadata.
- Code style, comments, tests and commits follow the existing frontend (section 11).
- The root `.editorconfig` sets a 2-space indent for everything. Add a `[*.{java,kts}]` section with `indent_size = 4`, so the Java code follows the usual Java convention.

### Architecture

The bar: a reviewer opening this repo during a hiring process should see a small, clean, conventional Spring application. Simple, but with no beginner mistakes. Not an architecture showcase.

**Package by feature, layered inside:**

```
com.alexwebcoder.pcshop
├─ PcShopApplication.java
├─ catalog/
│  ├─ CatalogController.java          GET /api/categories, /api/products, /api/products/{id}
│  ├─ CatalogService.java             read-only use cases, @Transactional(readOnly = true)
│  ├─ CatalogMapper.java              entity → response DTO, in one place
│  ├─ Category.java, Product.java, ProductSpec.java, SpecDefinition.java   JPA entities
│  ├─ CategoryRepository.java, ProductRepository.java
│  └─ dto/                            CategoryResponse, ProductResponse, ProductSpecResponse
├─ order/
│  ├─ OrderController.java            POST /api/orders
│  ├─ OrderService.java               the order use case: lines, prices, totals, persist
│  ├─ OrderPricing.java               pure totals/shipping calculation, unit-tested
│  ├─ OrderMapper.java
│  ├─ OrderRateLimiter.java           Bucket4j limit for order creation (section 9)
│  ├─ Order.java, OrderLine.java      JPA entities
│  ├─ OrderRepository.java
│  └─ dto/                            PlaceOrderRequest, OrderResponse, OrderLineDto, …
└─ common/
   ├─ GlobalExceptionHandler.java     @RestControllerAdvice → Problem Details
   ├─ NotFoundException.java, InvalidOrderException.java (or similar)
   ├─ LocalizedText.java              shared {de, en} record
   ├─ SecurityConfig.java             SecurityFilterChain, CORS (section 9)
   └─ OpenApiConfig.java
```

Exact class names may differ, the shape may not.

**Layer rules:**

- **Controllers are thin:** HTTP mapping, `@Valid` on the request body, call one service method, return a DTO. No repositories, no business logic, no try/catch.
- **Services hold the business logic and the transaction boundary** (`@Transactional` on public service methods, `readOnly = true` for reads). They return DTOs, so no entity ever leaves the service layer (important with `open-in-view=false`).
- **Repositories** are Spring Data interfaces: derived queries or `@Query`, no logic.
- **Entities never appear in the API**, neither as responses nor as request bodies. Requests and responses are records in `dto/`.
- **Features talk through services, not through each other's repositories.** `order` needs products: it calls a `CatalogService` method (e.g. "load these products by ids"), never `ProductRepository` directly. This keeps the boundary clean, and it's the seam where the shop could later be split into separate services.
- **Errors are handled in one place:** services throw meaningful exceptions (`NotFoundException`, `InvalidOrderException`), `GlobalExceptionHandler` turns them and validation errors into Problem Details with the right status.
- **No extra layers:** no facades, no `Service` interface + `ServiceImpl` pairs for a single implementation, no generic base classes, no "manager" or "helper" classes.

### Mistakes a reviewer would notice, and that must not appear

- Field injection (`@Autowired` on fields). Use constructor injection with `final` fields.
- `Optional.get()` without a check. Use `orElseThrow(...)` with a meaningful exception.
- `catch (Exception e)`, swallowed exceptions, `printStackTrace()`, `System.out.println`. Use an SLF4J logger with parameterized messages.
- Personal data in logs: no customer names, emails or addresses, not even in the `WARN` about mismatched totals. Log the order id instead.
- Money as `double` or `float`. Integer cents everywhere.
- Magic numbers. The shipping fee and the free-shipping threshold are named constants.
- `EAGER` fetching everywhere or N+1 queries. Associations are `LAZY` by default, fetched explicitly where needed.
- `ddl-auto=update` or `create`. Flyway owns the schema.
- Hard-coded URLs, credentials or settings in Java code. They belong in `application.yml` and environment variables.
- Wrong HTTP semantics: `200` with an error body, `500` for client mistakes. `201` for a created order, `400` for bad input, `404` for unknown ids.
- Leftovers: commented-out code, `TODO`s, unused imports or classes, Initializr's `HELP.md`, empty placeholder files.
- Tests that only verify mocks, `Thread.sleep` in tests, disabled tests.

---

## 4. API contract

Source of truth: `src/app/interceptors/mock-api.interceptor.ts`, `mock-api.data.ts` and the models in `src/app/models/`. Summary below.

**General JSON rules:**

- Field names in camelCase, exactly as in the TS models.
- Optional fields (`imageUrl`, `filterSpecKey`) are **omitted** from the JSON when there is no value, never `null`.
- Localized text is an object `{"de": "…", "en": "…"}`.
- Money is integer cents (`priceCents`, `totalCents` …).
- Timestamps are ISO-8601 strings in UTC (`"2026-12-01T10:15:30Z"`).
- Errors use RFC 9457 Problem Details (`application/problem+json`). The frontend only looks at the status code, but the body must be understandable when testing in Swagger.

### 4.1 `GET /api/categories`

→ `200`, array of categories in the order of the `CATEGORIES` array in the mocks (currently 9).

```json
{
  "id": "cat-1",
  "slug": "graphics-cards",
  "name": { "de": "Grafikkarten", "en": "Graphics cards" },
  "filterSpecKey": "vram",
  "imageUrl": "images/categories/graphics-cards.png"
}
```

### 4.2 `GET /api/products?categorySlug={slug}`

- Without the parameter → all products (currently 49) in the order of the `PRODUCTS` array.
- With the parameter → that category's products, same order.
- Unknown slug → `200` and `[]`, as in the mock, not 404.

```json
{
  "id": "gpu-1",
  "categorySlug": "graphics-cards",
  "name": { "de": "GeForce RTX 4070 SUPER 12 GB", "en": "GeForce RTX 4070 SUPER 12 GB" },
  "description": { "de": "…", "en": "…" },
  "manufacturer": "MSI",
  "priceCents": 79900,
  "imageUrl": "images/products/gpu-1.png",
  "available": true,
  "specs": [
    { "key": "vram", "label": { "de": "Grafikspeicher", "en": "Video memory" }, "value": "12 GB" }
  ]
}
```

`imageUrl` is a relative path, as in the mocks. Images stay in the frontend (`public/images`); the backend only returns the string. The order of `specs` within a product also matches the mocks.

### 4.3 `GET /api/products/{id}`

→ `200` and a single product. Unknown id → `404`.

### 4.4 `POST /api/orders`

Request body is a `PlaceOrderRequest`, i.e. an `Order` without `id` and `createdAt`:

```json
{
  "lines": [
    { "productId": "gpu-1", "name": { "de": "…", "en": "…" }, "priceCents": 79900, "quantity": 1, "specs": [] }
  ],
  "subtotalCents": 79900,
  "shippingCents": 0,
  "totalCents": 79900,
  "contact": { "fullName": "Max Mustermann", "email": "max.mustermann@beispiel.de" },
  "shippingAddress": { "street": "Musterstraße 12", "postalCode": "10115", "city": "Berlin", "country": "de" },
  "paymentMethod": "card"
}
```

Response → `201` with the full `Order`: everything above plus `id` and `createdAt`. The frontend renders the confirmation and writes its local history from this response.

**What the server does.** The mock had none of these checks, but a real backend does not trust prices coming from the browser.

1. **Validation** via Bean Validation. On failure `400` listing the invalid fields.
   - `lines` not empty, at most 50 lines. `quantity` between 1 and 10, matching `MAX_QUANTITY` in the cart.
   - `contact.fullName`, `street`, `city` not blank. `email` a valid email address.
   - `postalCode` matches `^\d{4,5}$`, as in the checkout form.
   - `country` is one of `de`, `at`, `ch`. `paymentMethod` is one of `card`, `paypal`, `invoice`.
2. **Regular product lines:** the product is looked up in the database. Not found → `400`, `available = false` → `400`. Name, price and specs in the stored order **come from the database**, not from the request.
3. **Configuration lines** (`productId` starts with `config-`): they don't exist in the database, they live only in the browser. The snapshot from the request is accepted as-is after validation (`priceCents > 0`, name and specs present). Known stage-1 limitation: the price of a configuration can only be verified once the configurator moves to the server.
4. **The server computes the totals itself**, using the same rules as `order.service.ts`:
   - `subtotal = Σ priceCents × quantity`;
   - shipping 499 cents, free from 10,000 cents, 0 for an empty subtotal;
   - `total = subtotal + shipping`.

   Totals from the request are ignored. If they differ from the computed ones, log a `WARN`.
5. **`id`** is `DEMO-` plus a number from a database sequence starting at 100000 (`DEMO-100000`, `DEMO-100001` …). Same format as the mock, without collisions.
6. The order and all its lines are saved in one transaction.
7. **Demo failure.** The README promises that a checkout with the email `fehler@beispiel.de` fails, so the demo can show how the frontend handles errors. Keep that behavior. If the email matches (case-insensitive) the property `shop.demo.failing-order-email` (default `fehler@beispiel.de`, empty disables it), respond with `500` and a Problem Details body "Simulated order failure", and save nothing.

No `GET /api/orders/...` endpoint.

---

## 5. Database schema

Flyway migrations live in `backend/src/main/resources/db/migration`. `spring.jpa.hibernate.ddl-auto=validate`: Flyway alone owns the schema.

| Table | Columns |
|---|---|
| `category` | `id varchar PK` (`cat-1`), `slug varchar unique not null`, `name_de`, `name_en`, `filter_spec_key varchar null`, `image_url varchar null`, `sort_order int not null` |
| `spec_definition` | Dictionary of spec labels (`SPEC_LABELS` in the mocks): `key varchar PK` (`vram`), `label_de`, `label_en` |
| `product` | `id varchar PK` (`gpu-1`), `category_id FK → category`, `name_de`, `name_en`, `description_de`, `description_en`, `manufacturer`, `price_cents int not null check (≥ 0)`, `image_url varchar null`, `available boolean not null`, `sort_order int not null` |
| `product_spec` | `product_id FK → product`, `position int`, `spec_key FK → spec_definition`, `value varchar`. PK `(product_id, position)` |
| `orders` | (`order` is a reserved word) `id varchar PK` (`DEMO-100000`), `created_at timestamptz`, `contact_full_name`, `contact_email`, `shipping_street`, `shipping_postal_code`, `shipping_city`, `shipping_country`, `payment_method varchar check in (…)`, `subtotal_cents`, `shipping_cents`, `total_cents`. Plus sequence `order_number_seq start 100000` |
| `order_line` | `id bigserial PK`, `order_id FK → orders`, `position int`, `product_id varchar` (**no FK**: it's a snapshot, and `config-…` ids are not in the catalog), `name_de`, `name_en`, `price_cents`, `quantity`, `specs jsonb` (snapshot of the specs in the same shape as in the JSON, via `@JdbcTypeCode(SqlTypes.JSON)`) |

**Why this shape.** The catalog is normalized: spec labels live in one place, like `SPEC_LABELS` in the mocks. An order stores a snapshot: if a product later changes or disappears, a placed order stays exactly as it was.

**Performance:** no N+1 when reading the catalog. Products with their specs are loaded in a fixed number of queries: fetch join, `@EntityGraph` or batch fetching, your choice, with a short comment on why. `spring.jpa.open-in-view=false`.

### Migrating the data from the mocks

Do not retype the catalog by hand: 49 products are easy to get subtly wrong. Instead, the script `tools/export-mock-catalog.ts` (run via `npx tsx`, nothing added to `package.json`) imports `CATEGORIES` and `PRODUCTS` from `mock-api.data.ts` and generates:

- `backend/src/main/resources/db/migration/V2__seed_catalog.sql`: the INSERT statements. `spec_definition` is collected from the products' specs, `sort_order` is the position in the array;
- `backend/src/test/resources/contract/categories.json` and `products.json`: the expected API responses.

Commit the script and both outputs, so the seed can be regenerated. The SQL file starts with a comment saying it is generated and by which script.

> Known quirk in the mocks: the English label of `ddrType` is `"RAM-Typ"`. Migrate it as-is, otherwise "one-to-one" breaks. If it gets fixed, fix it separately, in the mocks and the seed at the same time.

---

## 6. Frontend changes

Only these:

- **`proxy.conf.json`:** `/api` → `http://localhost:8080`, wired into `angular.json` → `serve` (dev). Services keep calling relative `/api/...` paths, so no `environment.ts` is needed and CORS stays closed (section 9).
- **`app.config.ts`:** in step 2, a temporary wrapper that sends only `/api/orders` to the mock and lets everything else through to the backend. In step 3 the interceptor is removed from `app.config.ts` entirely.
- **`mock-api.interceptor.ts` and `mock-api.data.ts` stay.** The frontend specs register the interceptor themselves and keep running against it. Update the interceptor's header comment: it is now a test fixture.
- **`deploy-pages.yml` is deleted in step 0:** this version cannot work on GitHub Pages without a backend. The live demo stays in the old repository.
- **README** is updated in step 3.

Nothing else in the frontend changes: no components, services or styles. `npm run build` and `npm test -- --watch=false` stay green after every step.

---

## 7. Configuration and running

**`application.yml`** holds local development defaults:

- database `jdbc:postgresql://localhost:5432/pcshop`, user and password `pcshop` / `pcshop` (local Docker only, not a secret);
- port 8080;
- `shop.demo.failing-order-email: fehler@beispiel.de`;
- Actuator: only `health` exposed.

Everything can be overridden with environment variables, without rebuilding: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SHOP_DEMO_FAILING_ORDER_EMAIL`, `SERVER_PORT`. An `application.yml` next to the JAR works too.

**`compose.yaml`** at the repo root:

- `postgres`: image `postgres:18`, port 5432, named volume, healthcheck via `pg_isready`. From image 18 on, the volume is mounted at `/var/lib/postgresql`, not `/var/lib/postgresql/data`.
- `backend`: built from `backend/Dockerfile`, profile `app`, waits for a healthy Postgres, gets `SPRING_DATASOURCE_URL` pointing at the `postgres` service.

**`backend/Dockerfile`:** multi-stage. Build in `eclipse-temurin:25-jdk` with the Gradle Wrapper, run in `eclipse-temurin:25-jre` as a non-root user via `java -jar`.

**One JAR with a fixed name.** By default the Boot Gradle plugin also builds a `-plain.jar` without dependencies, and a `*.jar` glob may pick that one ("no main manifest attribute"). So disable the plain `jar` task and give `bootJar` a fixed file name, e.g. `pc-shop-backend.jar`. The Dockerfile, README and CI refer to that exact name.

**The owner works on Windows.** The project must work there as well as on Linux and in CI:

- `backend/.gitattributes` forces LF for `gradlew` (and CRLF for `gradlew.bat`). A `gradlew` checked out with CRLF on Windows breaks the Linux Docker build with `bad interpreter`.
- `gradlew` is committed with the executable bit (`git update-index --chmod=+x backend/gradlew`), otherwise CI fails with `Permission denied`.
- The README shows the Windows (PowerShell) commands next to the bash ones.
- The Postgres port mapping in `compose.yaml` is `127.0.0.1:${POSTGRES_PORT:-5432}:5432`, so a locally installed Postgres on 5432 doesn't collide with the Docker one, and the database is never exposed beyond the machine.

**Three ways to run** (all documented in the README):

```bash
# 1. Development: database in Docker, backend from the IDE or like this
docker compose up -d
cd backend && ./gradlew bootRun    # Windows: .\gradlew.bat bootRun
cd frontend && npm start           # frontend on :4200, /api goes to :8080

# 2. Everything in Docker with one command
docker compose --profile app up --build

# 3. Plain JAR
cd backend && ./gradlew bootJar
java -jar build/libs/pc-shop-backend.jar   # plus SPRING_DATASOURCE_* if needed
```

---

## 8. Swagger / OpenAPI

The user checks the API by eye through Swagger, so documentation is part of every step, not a "later".

- Swagger UI at `http://localhost:8080/swagger-ui.html`, spec at `/v3/api-docs`.
- API info: title "PC Shop API", version, one or two sentences of description (demo shop, all data is fictional).
- Tags: `Catalog` and `Orders`.
- Every endpoint has `@Operation` with a plain-language `summary` and `description`. Every possible response code (`@ApiResponse`: 200/201, 400, 404, 500) is documented with when it happens.
- DTOs and their fields have `@Schema` with a description and an `example` taken from the real catalog (`gpu-1`, `graphics-cards` …), so "Try it out" works without editing the examples.
- The description of `POST /api/orders` explains the rules from section 4.4: the server recalculates prices and totals, `config-…` lines are accepted as snapshots, `fehler@beispiel.de` triggers the demo failure.

---

## 9. Security

The backend will later run publicly on AWS, and reviewers will look at how it is secured. Stage 1 has no login, so the goal is a small attack surface and sane defaults, each one explainable in an interview.

**Spring Security, without login.** Add it now, as one `SecurityFilterChain` bean that lists exactly what is open:

- `GET /api/categories`, `GET /api/products`, `GET /api/products/*`;
- `POST /api/orders`;
- Swagger UI and `/v3/api-docs/**`;
- `/actuator/health`.

Everything else is denied. Further:

- Stateless: no sessions (`SessionCreationPolicy.STATELESS`), no form login, no HTTP Basic, no generated default password in the log.
- CSRF protection is disabled, with a comment explaining why: the API uses no cookies or sessions, so a cross-site request has nothing to ride on. This is revisited when the admin with login arrives.
- Spring Security's default security headers stay on.

**CORS** is closed by default. Allowed origins come from `shop.cors.allowed-origins` (empty means no cross-origin requests at all). Locally it isn't needed thanks to the dev proxy. Never `*`.

**Input limits:**

- `@Size` on every string and collection in the request DTOs, e.g. names and street ≤ 200 characters, email ≤ 254, specs per line ≤ 20, spec values ≤ 200. `productId` matches `^[a-z0-9-]{1,64}$`.
- Request bodies are capped at 64 KB (larger → `413`).
- Only fields declared in the request DTOs reach the service. Totals from the client are never trusted (section 4.4).

**Rate limit on order creation.** A token bucket (Bucket4j) limits `POST /api/orders` to `shop.rate-limit.orders-per-minute` (default 20) for the whole application. Exceeded → `429` with Problem Details and a `Retry-After` header. A comment explains why it is global: a demo has little real traffic, and a per-client limit depends on which proxy's client IP can be trusted, which gets decided together with the deployment.

**Error responses** never contain stack traces, exception messages, SQL or class names: `server.error.include-stacktrace=never`, `server.error.include-message=never`, and the handler for unexpected exceptions returns a generic `500` Problem Details while the details go to the server log.

**Database access** only through Spring Data / JPA with bound parameters. No SQL or JPQL built by string concatenation.

**Configuration and infrastructure:**

- Secrets only via environment variables. The `pcshop` / `pcshop` defaults are for local Docker only, and the README says so.
- Actuator: only `health`, with `show-details: never`.
- Postgres in `compose.yaml` is published on `127.0.0.1` only, never on all interfaces.
- The container runs as a non-root user (section 7).
- Swagger UI stays on (it is part of the portfolio), but can be switched off via environment: `SPRINGDOC_SWAGGER_UI_ENABLED=false`, `SPRINGDOC_API_DOCS_ENABLED=false`.

**Untrusted data.** Everything stored with an order comes from the client. The frontend renders it through Angular's escaping, and any future admin UI must do the same.

**Security tests:**

- Paths and methods not listed above are denied, e.g. `DELETE /api/products/gpu-1`, `/actuator/env`.
- A `500` response contains no stack trace and no exception message.
- Oversized fields → `400`, oversized body → `413`.
- More orders than the limit → `429` (with a low limit set in the test).

Deliberately not in stage 1: HTTPS (terminated by the deployment), per-client rate limits, authentication and roles (with the admin).

---

## 10. Tests

Integration tests run against a real Postgres via Testcontainers (`@ServiceConnection`), not H2.

**Catalog:**

- **Contract test, the main "one-to-one" criterion.** `GET /api/categories` and `GET /api/products` match `contract/*.json` exactly: JSONAssert in STRICT mode, same array order, no extra fields, no `null` in place of an omitted field.
- `categorySlug=coolers` → 4 products. Unknown slug → `[]`.
- `GET /api/products/gpu-1` → 200, unknown id → 404.
- The schema was created by Flyway (the migrations actually ran), not by Hibernate.

**Orders:**

- Successful order → 201, `id` matching `DEMO-\d{6}`, totals computed by the server, order and lines stored in the database.
- A tampered price in the request is ignored; the stored order has the database price.
- Shipping is 499 cents below the threshold and 0 from the threshold on.
- Unknown product → 400. Unavailable product → 400 (exactly one product in the mocks has `available: false`).
- Validation errors → 400 naming the fields.
- A `config-…` line is accepted.
- `fehler@beispiel.de` → 500, and nothing new in the database.

**Unit test:** totals and shipping calculation.

---

## 11. Code style: match the existing frontend

The backend must read like it was written by the same person as the frontend. Look at the existing TypeScript code and commits before writing anything.

### Comments

- **Comment sparingly.** In the frontend, about 22 of 56 source files have any comments at all. Trivial code stays uncommented.
- **Comments explain why, never what:** the design decision, the trade-off, the constraint. Frontend examples:
  - `Configured PCs are stored as synthetic Product-shaped entries rather than changing CartItem's {productId, quantity} shape …`
  - `Simulated network latency so loading states are actually observable in the demo.`
- **Javadoc** (`/** … */`) on a class, record or method only when its role or a decision behind it is not obvious. Single facts get a one-line Javadoc, like `/** Part of the profile page's "reset demo data" action. */`.
- **`//` line comments** for deliberate simplifications and for intentionally ignored cases. When something is a demo simplification, say what a real system would need, like the PSU headroom comment in `pc-compatibility.ts`.
- Plain, complete English sentences. Em dashes for asides are fine. Identifiers in `{@code …}` inside Javadoc.
- Name the reason in business terms (snapshot, trust boundary, one-to-one contract), not in framework jargon.

### Tests

- Test names describe behavior, like the frontend specs (`returns no results for an empty query`, `charges the flat rate below the free-shipping threshold`). In Java: descriptive method names such as `returnsEmptyListForUnknownCategorySlug`, no `test` prefix.
- One behavior per test.

### Commits

Match the existing history:

- Imperative subject line in sentence case, no trailing period, no `feat:`/`fix:` prefixes. An area prefix is fine when it helps: `Catalog: load products with specs in one query`, `Backend: add Flyway schema for orders`.
- Blank line, then a body wrapped at about 72 characters that explains why, and what was verified if it isn't obvious.
- For a change with several parts, a `- ` bullet list in the body, like the existing "Deploy to GitHub Pages" commit.

---

## 12. Steps

### Before you start (done by the user)

Create an empty repository on GitHub under the portfolio account, e.g. `portfolio-pc-shop-fullstack`, **without** README, `.gitignore` or license (otherwise the first push is rejected), and push a copy with history:

```bash
git clone https://github.com/alex-web-coder/portfolio-pc-shop portfolio-pc-shop-fullstack
cd portfolio-pc-shop-fullstack
git remote set-url origin https://github.com/alex-web-coder/portfolio-pc-shop-fullstack.git
git push -u origin main
```

Then put this file into `docs/backend-stage-1.md` and commit it. Before the first commit, check `git config user.name` and `git config user.email` in this folder and set them locally to the portfolio account, so no private identity ends up in the history. In the GitHub repository settings, enable Dependabot alerts and secret scanning (free for public repositories).

**Agent environment:** JDK 25, a running Docker (for Testcontainers and compose), Node per `.nvmrc` (`frontend/.nvmrc` after step 0).

- Locally, Docker Desktop must be started before running the tests.
- In a cloud Claude Code session the Docker daemon may not be running: start `dockerd` in the background. Java there may be older than 25: install JDK 25 or let the Gradle toolchain (foojay-resolver plugin) download it.
- If Docker or JDK 25 still don't work, say so right away. Never skip tests silently and never replace Testcontainers with H2.

### Step 0: Move the frontend into `frontend/`

Target layout: section 3. No code changes in this step, only moves and the path fixes they require.

- **Commit 1, pure move:** `git mv` everything that belongs to the Angular app into `frontend/`: `src/`, `public/`, `angular.json`, `package.json`, `package-lock.json`, `tsconfig*.json`, `.nvmrc`, `.prettierrc`, `.vscode/`, `.gitignore`, `README.md`. Nothing else in this commit, so Git detects the renames and `git log --follow` and blame keep working.
- **Commit 2, path fixes:**
  - `frontend/.gitignore` keeps working as-is (its `/dist`, `/node_modules` … are now relative to `frontend/`). Add a small root `.gitignore` for IDE and OS files only.
  - `frontend/README.md`: fix relative links that now point one level up (`docs/screenshots/…` → `../docs/screenshots/…`, `docs/mvp.md` → `../docs/mvp.md`). Links into `src/app/…` stay valid.
  - Root `README.md`: new, short project overview. What the project is, that the live frontend-only demo is in the old repository, and links to `frontend/README.md` and `docs/`. It grows in step 3.
  - `.github/workflows/ci.yml`: the frontend job runs in `frontend/` (`defaults.run.working-directory`, `node-version-file: frontend/.nvmrc`, `cache-dependency-path: frontend/package-lock.json`).
  - Delete `.github/workflows/deploy-pages.yml`.
  - `.editorconfig` and `docs/` stay at the root.
- `npm ci`, `npm run build` and `npm test -- --watch=false` in `frontend/` are green, and CI is green.

**Manual check:** `cd frontend && npm start`, the site on `:4200` works exactly as before. `git log --follow frontend/src/app/app.config.ts` shows the old history.

### Step 1: Skeleton

- Project in `backend/`: Gradle Wrapper, Spring Boot 4.1.x, Java toolchain 25, dependencies from section 2. Downloading a skeleton from start.spring.io or writing `build.gradle.kts` by hand are both fine, but the result must look like a regular Initializr project.
- `application.yml`, `compose.yaml`, `Dockerfile`, `frontend/proxy.conf.json`, `backend/.gitignore`, `backend/.gitattributes`, fixed JAR name (section 7).
- OpenAPI config with the API info (no endpoints yet).
- Security baseline from section 9: `SecurityFilterChain` (only health and Swagger open so far), stateless, CORS property, error settings, Actuator exposure.
- Test: the application context starts on Testcontainers.
- CI: a second job `backend` in `.github/workflows/ci.yml` with `setup-java` (Temurin 25) and `./gradlew build` in `backend/`. Leave the frontend job alone.
- The frontend still runs fully on mocks.

**Manual check:**
- `docker compose up -d`, then `./gradlew bootRun` → `http://localhost:8080/actuator/health` returns `UP`, Swagger UI opens (empty for now).
- `docker compose --profile app up --build` starts as well.
- The site on `:4200` works as before.

### Step 2: Catalog from the database

- Migrations `V1__catalog_schema.sql` and `V2__seed_catalog.sql` (generated by the script from section 5).
- Entities, repositories, service, controller and DTOs for `GET /api/categories`, `GET /api/products`, `GET /api/products/{id}`.
- Error handling (404, generic 500) via `@RestControllerAdvice` with Problem Details.
- Security: open the three catalog `GET` endpoints, test that other methods on them are denied and that a 500 leaks nothing.
- Swagger documentation for the catalog endpoints.
- Catalog tests from section 10.
- Frontend: the temporary wrapper in `app.config.ts`. Catalog goes to the backend, `/api/orders` still to the mock.

**Manual check:**
- The site on `:4200` looks and behaves exactly as before, but the browser's Network tab shows `/api/products` hitting the server. Stop the backend and the catalog stops loading.
- In Swagger, `GET /api/products?categorySlug=coolers` returns 4 products.

### Step 3: Orders in the database

- Migration `V3__orders.sql`.
- `POST /api/orders` with all rules from section 4.4, validation, Problem Details for 400 and 500.
- Security: open `POST /api/orders`, input size limits, 64 KB body cap, rate limit with `429`, and the remaining security tests from section 9.
- Swagger documentation for orders.
- Order tests from section 10.
- Frontend: interceptor removed from `app.config.ts`, its header comment updated.
- READMEs:
  - root `README.md`: how to run everything (the three ways from section 7), a short architecture overview, link to Swagger UI, the live frontend-only demo in the old repository;
  - `backend/README.md`: backend architecture (section 3), API overview, configuration and environment variables, tests;
  - `frontend/README.md`: the "Data access" section rewritten for the real backend.

**Manual check:**
- Place an order on `:4200` → order number like `DEMO-100000`, the order shows up on the profile page.
- In the database:
  ```bash
  docker compose exec postgres psql -U pcshop -c "select id, total_cents, created_at from orders"
  ```
- An order with the email `fehler@beispiel.de` shows the error and does not reach the database.

---

## 13. Working rules

- Strictly step by step. After each step: backend and frontend tests green → commit in the style of section 11 → report → **stop**. The report covers what was done, which files changed, how to check it manually, and which decisions you made yourself and why.
- If the user explicitly tells you to run several steps in one go, skip the stops but not the rest: each step still ends green, with its own commit(s) and its own section in the final report. Never one big commit for the whole stage.
- Push only when the user asks.
- No dependencies, endpoints, fields or features beyond this document. If you think something should be added, propose it in the report instead of doing it.
- Never change a JSON shape for the backend's convenience: the backend adapts, not the frontend.
- No frontend refactoring.
- Plain, "boring" Spring: controllers, services, Spring Data repositories, records for DTOs, constructor injection. No hexagonal architecture, no home-grown frameworks, no magic.
- If a test fails, fix the cause, not the test. If something in this document is impossible or contradicts the code, stop and ask.

---

## 14. Stage 1 is done when

- The frontend runs against the backend with no interceptor in `app.config.ts`. A visitor sees no difference from the live demo, except that orders are stored.
- The catalog contract test is green, and all tests are green locally and in CI.
- Swagger UI documents all 4 endpoints well enough to check them without reading the code.
- The code follows the layer rules of section 3 and contains none of the mistakes listed there. Go through that list before the final commit of every step.
- Everything in section 9 is in place and covered by its tests.
- The project starts in each of the three ways from section 7.

---

## 15. Future ideas (optional, NOT part of stage 1)

> **Do not implement anything from this section, and do not prepare hooks, abstractions or dependencies for it.** It is context only: it shows where the project is heading, so that stage 1 doesn't make these steps harder by accident. Each idea becomes its own brief and its own stage later.

The point of these stages is a portfolio that shows technologies often asked for in job postings, each one with a real, explainable place in the shop. Rough order, one technology at a time:

1. **Deployment to AWS.** The backend as a JAR or container, Postgres as a managed database, the frontend served alongside, HTTPS. Budget alert from day one.
2. **Spring AI: configurator assistant.** "Build me a gaming PC for 1,500 euros": the assistant picks parts from the real catalog and the existing compatibility rules check the result.
3. **Kafka for orders.** The existing order flow already fits: after an order is saved, the shop publishes an `OrderPlaced` event that other services subscribe to. No new shop features are needed for this.
   - Reliable publishing via the **transactional outbox** pattern, so a saved order never loses its event.
   - Consumers must be **idempotent**: Kafka delivers at least once, so duplicate events must be harmless.
   - Idempotent order creation as well: the frontend sends an `Idempotency-Key` header with `POST /api/orders`, and a repeated request returns the existing order instead of creating a second one.
4. **Inventory service on Quarkus.** Owns the stock per product. On `OrderPlaced` it reserves stock and answers with `StockReserved` or `OutOfStock`, and the shop shows real availability and order status. A real domain role with REST, Hibernate Panache and Kafka. The shop sends no emails, so no notification service.
5. **Admin service in Kotlin + Spring Boot.** Catalog management (categories, products, specs, prices) and order status. Familiar framework, new language. Needs login, e.g. Keycloak or Spring Security. Open question for then: whether the admin writes to the catalog database directly or publishes catalog changes as events.
6. **MongoDB for product reviews and ratings.** A new feature whose data is naturally document-shaped.
7. **Smaller additions:** Redis as a cache for the read-only catalog, per-client rate limits, and moving the compatibility check to the server, which also closes the stage-1 gap where `config-…` prices are trusted.

One message broker is enough: Kafka covers the concept, no ActiveMQ on top.
