#!/usr/bin/env node
// MCP server for the PC Shop catalog. Read-only: it only calls GET endpoints.
// stdout carries the MCP protocol, so every log line goes to stderr.

import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import type { CallToolResult } from "@modelcontextprotocol/sdk/types.js";
import { z } from "zod";

import { MAX_RESULTS, filterProducts, summarize } from "./search.js";
import { BASE_URL, ShopApiError, fetchProducts } from "./shopApi.js";

const server = new McpServer({ name: "pc-shop", version: "1.0.0" });

server.registerTool(
  "search_products",
  {
    title: "Search products",
    description:
      "Search the PC Shop catalog (PC hardware: graphics cards, processors, mainboards, memory, " +
      "power supplies, cases, storage, CPU coolers, prebuilt PCs). Matches the query against product " +
      "name, manufacturer and description (English and German, case-insensitive, all words must " +
      "match) and can filter by category, maximum price and availability. Returns at most " +
      `${MAX_RESULTS} products as id, name, price in euros and availability, plus the total number ` +
      "of matches. Call with no arguments to browse the whole catalog.",
    inputSchema: {
      query: z
        .string()
        .optional()
        .describe('Words to look for, e.g. "rtx 4070" or "MSI". Omit to match every product.'),
      categorySlug: z
        .string()
        .optional()
        .describe('Only search this category, by its slug, e.g. "graphics-cards" or "coolers".'),
      maxPriceEur: z.number().positive().optional().describe("Only products costing at most this many euros."),
      onlyAvailable: z.boolean().optional().describe("If true, only products that can be ordered right now."),
    },
    annotations: { readOnlyHint: true, openWorldHint: false },
  },
  async ({ query, categorySlug, maxPriceEur, onlyAvailable }) =>
    runTool(async () => {
      const products = await fetchProducts(categorySlug);
      const matches = filterProducts(products, { query, maxPriceEur, onlyAvailable });
      const result: Record<string, unknown> = {
        total: matches.length,
        products: matches.slice(0, MAX_RESULTS).map(summarize),
      };
      if (matches.length > MAX_RESULTS) {
        result.note = `Only the first ${MAX_RESULTS} of ${matches.length} are shown. Narrow the search to see the rest.`;
      }
      if (categorySlug && products.length === 0) {
        result.note = `The category "${categorySlug}" has no products. Check that the slug is right.`;
      }
      return JSON.stringify(result, null, 2);
    }),
);

/** Runs a tool body and turns any failure into an error result the model can read. */
async function runTool(body: () => Promise<string>): Promise<CallToolResult> {
  try {
    return { content: [{ type: "text", text: await body() }] };
  } catch (error) {
    const message =
      error instanceof ShopApiError ? error.message : "Unexpected error in the MCP server. See its log for details.";
    if (!(error instanceof ShopApiError)) console.error(error);
    return { content: [{ type: "text", text: message }], isError: true };
  }
}

await server.connect(new StdioServerTransport());
console.error(`PC Shop MCP server running on stdio, shop API: ${BASE_URL}`);
