# Alex Web Coder's PC Shop — full stack

A portfolio project: a fictional PC-hardware shop with a compatibility-checking PC configurator.
An Angular 22 frontend runs against a Spring Boot 4 + PostgreSQL backend that serves the catalog
and stores orders.

**Live demo (frontend only, mock API):** https://alex-web-coder.github.io/portfolio-pc-shop/ —
served from the original [`portfolio-pc-shop`](https://github.com/alex-web-coder/portfolio-pc-shop)
repository. This repository continues it with a real backend, so it does not run on GitHub Pages.

## Repository layout

| Folder | What |
| --- | --- |
| [`frontend/`](frontend/README.md) | Angular 22 app: features, screenshots, architecture, tests |
| [`backend/`](backend/README.md) | Spring Boot 4 API: architecture, endpoints, configuration, tests |
| [`mcp-server/`](mcp-server/README.md) | Read-only MCP server: lets Claude Desktop or Claude Code search the catalog |
| [`tools/`](tools/export-mock-catalog.ts) | Exports the frontend's mock catalog as the backend's seed and API contract |
| [`docs/`](docs/) | [MVP scope](docs/mvp.md) and the [backend stage 1 brief](docs/backend-stage-1.md) |

## Architecture in short

```
Browser ──► Angular dev server :4200 ──/api──► Spring Boot :8080 ──► PostgreSQL :5432
                                                  │  ▲
                              chat: Spring AI ──► │  │ ◄── GET /api/...
                                                  ▼  │
                                  Claude ◄──  MCP server :3001 (Node)
```

- The frontend calls relative `/api/...` paths. In development the Angular dev server proxies them to
  the backend ([`proxy.conf.json`](frontend/proxy.conf.json)). In the Docker image Spring Boot serves
  the built site itself. Either way site and API share one origin, so no CORS is needed.
- The backend serves the catalog read-only and stores orders. It recalculates every price and total
  itself instead of trusting the browser.
- Cart, comparison, configurator, search and the demo profile stay in the browser, as before.
- The **AI assistant** chat answers through Spring AI and Claude, which find products through the
  shop's own MCP server. See [docs/chat-assistant.md](docs/chat-assistant.md).

API documentation: **Swagger UI at http://localhost:8080/swagger-ui.html** once the backend runs.

## Running it

Requirements: Docker, JDK 25 and Node (version in [`frontend/.nvmrc`](frontend/.nvmrc)).
The database credentials `pcshop` / `pcshop` are for the local Docker database only.

### 1. Development: database in Docker, backend and frontend locally

```bash
docker compose up -d                  # PostgreSQL on 127.0.0.1:5432
cd backend && ./gradlew bootRun       # API on http://localhost:8080
cd frontend && npm install && npm start   # site on http://localhost:4200
```

```powershell
docker compose up -d
cd backend; .\gradlew.bat bootRun
cd frontend; npm install; npm start
```

If port 5432 is taken by a local PostgreSQL, start the database with `POSTGRES_PORT=5433` and point
the backend at it with `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/pcshop`.

### 2. Everything in Docker with one command

```bash
docker compose --profile app up --build   # site and API on http://localhost:8080
ANTHROPIC_API_KEY=sk-ant-... docker compose --profile app up --build   # the same, with the AI chat on
```

Without `ANTHROPIC_API_KEY` everything runs except the chat, which says it is not set up.

The image builds the Angular site and bundles it into the Spring Boot JAR, so one container serves
the site and the API from the same origin. This is also the shape intended for deployment.

### On a server (e.g. one AWS EC2 instance)

The same compose file runs the whole stack on one machine. Settings and the API key go into a `.env`
file next to `compose.yaml`; docker compose reads it, nothing is edited in the repository:

```bash
git clone <repository-url> && cd portfolio-pc-shop-fullstack   # later: git pull
cp .env.example .env && nano .env    # ANTHROPIC_API_KEY=..., APP_BIND=0.0.0.0, APP_PORT=80
chmod 600 .env
docker compose --profile app up -d --build
```

Only port 80 needs to be open in the security group. PostgreSQL (5432) and the MCP server (3001)
stay bound to the server's loopback interface.

### 3. Plain JAR

```bash
docker compose up -d
cd backend && ./gradlew bootJar
java -jar build/libs/pc-shop-backend.jar
```

```powershell
docker compose up -d
cd backend; .\gradlew.bat bootJar
java -jar build\libs\pc-shop-backend.jar
```

Database and other settings come from environment variables, see
[backend configuration](backend/README.md#configuration).

## Tests

```bash
cd backend && ./gradlew build              # needs a running Docker for Testcontainers
cd frontend && npm test -- --watch=false
```

CI runs both on every push ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)).
