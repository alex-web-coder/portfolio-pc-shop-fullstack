# PC Shop MCP server

A small, read-only [Model Context Protocol](https://modelcontextprotocol.io) server that lets an AI client
such as Claude Desktop or Claude Code search the PC Shop catalog. It talks to the shop's existing REST API
and never changes any data.

```
Claude Desktop / Claude Code ──stdio──► MCP server (Node) ──HTTP GET──► Spring Boot API :8080
```

## Tools

| Tool | What it does | API call |
| --- | --- | --- |
| `search_products` | Text search over name, manufacturer and description (English and German), filters by category, maximum price in euros and availability. Returns up to 20 products (id, name, price in €, availability) and the total number of matches. | `GET /api/products?categorySlug=…` |

The backend can only filter by category, so text, price and availability filtering happens in this server
([`src/search.ts`](src/search.ts)).

## Code

| File | What |
| --- | --- |
| [`src/index.ts`](src/index.ts) | Creates the server, registers the tools, connects the stdio transport |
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

The server reads the API address from `SHOP_API_URL` (default `http://localhost:8080`).

`npm start` runs it, but an MCP server over stdio is meant to be started by a client, not by hand:
it waits silently for protocol messages on stdin.

## Try it in the MCP Inspector

```bash
npx @modelcontextprotocol/inspector node dist/index.js
```

This opens a web UI. Connect, open **Tools**, pick `search_products` and run it with e.g. `query = rtx 4070`.

Without a browser, the Inspector's CLI mode works too:

```bash
npx @modelcontextprotocol/inspector --cli node dist/index.js --method tools/list
npx @modelcontextprotocol/inspector --cli node dist/index.js \
  --method tools/call --tool-name search_products --tool-arg query="rtx 4070" --tool-arg maxPriceEur=1000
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
