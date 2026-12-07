#!/usr/bin/env node
// Entry point of the PC Shop MCP server. Read-only: it only calls GET endpoints.
//
//   node dist/index.js          stdio: started by a local client such as Claude Desktop
//   node dist/index.js --http   Streamable HTTP on HOST:PORT (default 127.0.0.1:3001), path /mcp
//
// With stdio, stdout carries the protocol, so every log line goes to stderr.

import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";

import { startHttpServer } from "./http.js";
import { BASE_URL } from "./shopApi.js";
import { createServer } from "./tools.js";

if (process.argv.includes("--http")) {
  startHttpServer(Number(process.env.PORT ?? 3001), process.env.HOST ?? "127.0.0.1");
} else {
  await createServer().connect(new StdioServerTransport());
  console.error("PC Shop MCP server running on stdio");
}
console.error(`Shop API: ${BASE_URL}`);
