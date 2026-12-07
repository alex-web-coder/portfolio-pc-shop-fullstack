# AI shopping assistant

A chat in the shop that answers questions about the catalog. The language model never sees the
database: it finds products through the shop's own MCP server, the same server that Claude Desktop or
Claude Code can use directly.

## Architecture

```
Browser: chat panel (Angular)
  │  POST /api/chat, answer streamed back as Server-Sent Events
  ▼
Spring Boot: ChatController → ChatService → Spring AI ChatClient ──► Claude (Anthropic API)
  │                                              ▲  the model asks for tool calls,
  │  MCP client, Streamable HTTP                 │  Spring AI runs them and sends back the results
  ▼                                              │
mcp-server (Node, TypeScript) :3001/mcp ─────────┘
  │  GET /api/categories, /api/products, /api/products/{id}
  ▼
Spring Boot REST API → PostgreSQL
```

1. The browser sends the recent conversation (at most 10 messages) and the UI language. The backend
   stores no chat history.
2. `ChatService` adds the system prompt ([`system-prompt.st`](../backend/src/main/resources/chat/system-prompt.st))
   and the MCP server's tools, then calls Claude through Spring AI.
3. Claude decides which tools to call (`search_products`, `get_product`, `list_categories`).
   Spring AI forwards each call to the MCP server, which reads the shop's REST API.
4. The final answer streams back as `delta` events, then `done`, or `error` if it fails midway.
5. The frontend turns Markdown links such as `[RTX 4070](/components/graphics-cards/gpu-1)` into
   router links. Only paths inside the shop become links, and nothing is inserted as HTML.

## Why a separate MCP server

Spring AI could call `CatalogService` directly through `@Tool` methods. That would be simpler, but
the tools would then only work inside this backend. As an MCP server they are a standalone adapter
to the shop's public API:

- any MCP client can use them (Claude Desktop, Claude Code, the MCP Inspector, the shop's own chat);
- they are written and deployed independently, in a different language, and can run anywhere, e.g. in AWS;
- the boundary is the public REST API, so the tools can only do what any visitor can do: read.

The cost is an extra network hop and a second service to run.

## Limits and failure modes

| Case | Behaviour |
| --- | --- |
| No `ANTHROPIC_API_KEY` | The shop runs normally; `/api/chat` answers `503` and the panel says the assistant is not set up |
| More than 10 messages a minute or 1000 a day, application-wide | `429` with `Retry-After`; the daily cap bounds the LLM cost |
| MCP server down | The backend still starts (the MCP client connects on first use); the answer ends with an `error` event |
| Invalid conversation | `400` with the invalid fields (roles `user`/`assistant`, at most 20 messages of 4000 characters, last one from the user, language `de`/`en`) |
| Long answer | `max-tokens: 1024`; the request may take up to 120 s |

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `ANTHROPIC_API_KEY` | empty | Anthropic API key; without it the chat is off |
| `SPRING_AI_ANTHROPIC_CHAT_MODEL` | `claude-haiku-5-5` | Model |
| `MCP_SERVER_URL` | `http://localhost:3001` | Base address of the MCP server |
| `SHOP_CHAT_REQUESTS_PER_MINUTE` / `SHOP_CHAT_REQUESTS_PER_DAY` | `10` / `1000` | Rate limits |

## Running it

```bash
ANTHROPIC_API_KEY=sk-ant-... docker compose --profile app up --build
```

Open http://localhost:8080 and click **AI assistant** in the menu. In local development run the MCP
server with `cd mcp-server && npm run start:http` next to `bootRun` and `npm start`.

## Future work

- **AWS deployment** of the MCP server, with authentication on `/mcp` (a token or a private network).
- Rate limits per client instead of application-wide, once the trusted proxy is known.
- Tests for the frontend chat service and panel.
