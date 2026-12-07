# PC Shop MCP server

A small, read-only [Model Context Protocol](https://modelcontextprotocol.io) server that lets an AI client
search the PC Shop catalog. It talks to the shop's existing REST API and never changes any data.

It speaks two transports:

```
Claude Desktop / Claude Code ──stdio──────────────────► MCP server ──HTTP GET──► Spring Boot API :8080
Shop chat (Spring AI backend) ──Streamable HTTP /mcp──► MCP server ──HTTP GET──► Spring Boot API :8080
```

- **stdio** (default): a local client starts the server as a child process and talks to it over
  stdin/stdout. There is no port; the server lives as long as the client.
- **Streamable HTTP** (`--http`): a network service on port 3001, used by the shop's own chat assistant.
  It is stateless: every `POST /mcp` gets a fresh server, so several instances can run side by side.

## Tools

| Tool | What it does | API call |
| --- | --- | --- |
| `list_categories` | All categories with slug and English name | `GET /api/categories` |
| `search_products` | Text search over name, manufacturer and description (English and German), filters by category, maximum price in euros and availability. Returns up to 20 products (id, category, name, manufacturer, price in €, availability) and the total number of matches. | `GET /api/products?categorySlug=…` |
| `get_product` | One product with description and all technical specs | `GET /api/products/{id}` |

The backend can only filter by category, so text, price and availability filtering happens in this server
([`src/search.ts`](src/search.ts)).

## Code

| File | What |
| --- | --- |
| [`src/index.ts`](src/index.ts) | Entry point: picks the stdio or the HTTP transport |
| [`src/tools.ts`](src/tools.ts) | `createServer()`: the MCP server and its three tools |
| [`src/http.ts`](src/http.ts) | Streamable HTTP transport on plain `node:http`, plus `GET /health` |
| [`src/shopApi.ts`](src/shopApi.ts) | `fetch` wrapper for the REST API: 10 s timeout, turns HTTP and network errors into readable messages |
| [`src/search.ts`](src/search.ts) | Pure filtering and the compact product summary |

Errors never crash the server: a 404, 429, other HTTP error, network failure or timeout comes back to the
model as a tool result with `isError: true` and a plain-English message. stdout carries the MCP protocol,
so the server logs only to stderr.

## Setup

Requirements: Node (version in [`.nvmrc`](.nvmrc)) and a running backend, see the
[root README](../README.md#running-it). The quickest way is `docker compose --profile app up --build`
in the repository root.

```bash
cd mcp-server
npm install
npm run build        # compiles src/ to dist/
```

| Variable | Default | Meaning |
| --- | --- | --- |
| `SHOP_API_URL` | `http://localhost:8080` | Base address of the shop's REST API |
| `PORT` | `3001` | HTTP mode only |
| `HOST` | `127.0.0.1` (`0.0.0.0` in Docker) | HTTP mode only: interface to listen on |

```bash
npm run start:http   # HTTP mode: http://127.0.0.1:3001/mcp, health check on /health
npm start            # stdio mode
```

In stdio mode the server waits silently for protocol messages on stdin: it is meant to be started by
a client, not by hand.

### Docker

```bash
docker build -t pc-shop-mcp-server .
docker run --rm -p 127.0.0.1:3001:3001 -e SHOP_API_URL=http://host.docker.internal:8080 pc-shop-mcp-server
```

The repository's `compose.yaml` runs it next to the backend (`docker compose --profile app up`).

### Security

`/mcp` has no authentication yet. Locally the port is bound to 127.0.0.1, and in Docker Compose the
backend reaches the server over the internal network. Before it is deployed anywhere public, it needs
a token check or a private network; that is part of the AWS stage.

## Try it in the MCP Inspector

```bash
npx @modelcontextprotocol/inspector node dist/index.js
```

This opens a web UI. Connect, open **Tools**, pick `search_products` and run it with e.g. `query = rtx 4070`.
For the HTTP mode, start the server with `npm run start:http`, then choose the transport
**Streamable HTTP** and the URL `http://localhost:3001/mcp` in the Inspector.

Without a browser, the Inspector's CLI mode works too:

```bash
npx @modelcontextprotocol/inspector --cli node dist/index.js --method tools/list
npx @modelcontextprotocol/inspector --cli node dist/index.js \
  --method tools/call --tool-name search_products --tool-arg query="rtx 4070" --tool-arg maxPriceEur=1000
npx @modelcontextprotocol/inspector --cli http://localhost:3001/mcp --transport http \
  --method tools/call --tool-name get_product --tool-arg id=gpu-1
```

## Connect Claude Desktop

Open **Settings → Developer → Edit Config** to get to `claude_desktop_config.json`
(Windows: `%APPDATA%\Claude\`, macOS: `~/Library/Application Support/Claude/`) and add the server
with the absolute path to `dist/index.js`:

```json
{
  "mcpServers": {
    "pc-shop": {
      "command": "node",
      "args": ["C:\\path\\to\\portfolio-pc-shop-fullstack\\mcp-server\\dist\\index.js"],
      "env": { "SHOP_API_URL": "http://localhost:8080" }
    }
  }
}
```

Restart Claude Desktop fully (quit from the tray, not just close the window). The tools then appear under
the connectors menu of the chat box. Ask e.g. *"Which graphics cards under 800 € are in stock?"*.
Server logs end up in Claude Desktop's log folder as `mcp-server-pc-shop.log`.

## Connect Claude Code

```bash
claude mcp add pc-shop --env SHOP_API_URL=http://localhost:8080 -- node /absolute/path/to/mcp-server/dist/index.js
```

`claude mcp list` shows whether it connected; inside a session `/mcp` lists its tools.
