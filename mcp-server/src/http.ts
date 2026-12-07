// Streamable HTTP transport, for clients that reach the server over the network
// (the shop's Spring Boot backend). Stateless: every POST /mcp gets a fresh server
// and transport, so any number of instances can run behind a load balancer.

import { createServer as createHttpServer, type ServerResponse } from "node:http";
import { StreamableHTTPServerTransport } from "@modelcontextprotocol/sdk/server/streamableHttp.js";

import { createServer } from "./tools.js";

const MAX_BODY_BYTES = 100_000;

export function startHttpServer(port: number, host: string): void {
  const httpServer = createHttpServer(async (req, res) => {
    const path = new URL(req.url ?? "/", "http://localhost").pathname;

    if (path === "/health" && req.method === "GET") {
      res.writeHead(200, { "Content-Type": "application/json" }).end('{"status":"ok"}');
      return;
    }
    if (path !== "/mcp") {
      res.writeHead(404).end();
      return;
    }
    // Stateless servers have no session to stream to (GET) or end (DELETE).
    if (req.method !== "POST") {
      sendJsonRpcError(res, 405, "Method not allowed. This server is stateless: use POST.");
      return;
    }
    if (Number(req.headers["content-length"] ?? 0) > MAX_BODY_BYTES) {
      sendJsonRpcError(res, 413, "Request body too large.");
      return;
    }

    const server = createServer();
    const transport = new StreamableHTTPServerTransport({ sessionIdGenerator: undefined });
    res.on("close", () => {
      void transport.close();
      void server.close();
    });
    try {
      await server.connect(transport);
      await transport.handleRequest(req, res);
    } catch (error) {
      console.error(error);
      if (!res.headersSent) sendJsonRpcError(res, 500, "Internal server error.");
    }
  });

  httpServer.listen(port, host, () => {
    console.error(`PC Shop MCP server listening on http://${host}:${port}/mcp`);
  });
}

function sendJsonRpcError(res: ServerResponse, status: number, message: string): void {
  res
    .writeHead(status, { "Content-Type": "application/json" })
    .end(JSON.stringify({ jsonrpc: "2.0", error: { code: -32000, message }, id: null }));
}
