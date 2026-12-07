// The MCP server and its three read-only tools. The transport (stdio or HTTP) is
// chosen in index.ts; the tools don't know or care which one carries them.

import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import type { CallToolResult } from "@modelcontextprotocol/sdk/types.js";
import { z } from "zod";

import { MAX_RESULTS, filterProducts, summarize } from "./search.js";
import { ShopApiError, fetchCategories, fetchProduct, fetchProducts } from "./shopApi.js";

const READ_ONLY = { readOnlyHint: true, openWorldHint: false };

export function createServer(): McpServer {
  const server = new McpServer({ name: "pc-shop", version: "1.0.0" });

  server.registerTool(
    "list_categories",
    {
      title: "List categories",
      description:
        "List all product categories of the PC Shop with their slug and English name. Use a slug as " +
        "categorySlug in search_products.",
      annotations: READ_ONLY,
    },
    async () =>
      runTool(async () => {
        const categories = await fetchCategories();
        return categories.map((category) => ({ slug: category.slug, name: category.name.en }));
      }),
  );

  server.registerTool(
    "search_products",
    {
      title: "Search products",
      description:
        "Search the PC Shop catalog (PC hardware: graphics cards, processors, mainboards, memory, " +
        "power supplies, cases, storage, CPU coolers, prebuilt PCs). Matches the query against product " +
        "name, manufacturer and description (English and German, case-insensitive, all words must " +
        "match) and can filter by category, maximum price and availability. Returns at most " +
        `${MAX_RESULTS} products as id, category, name, manufacturer, price in euros and availability, ` +
        "plus the total number of matches. Call with no arguments to browse the whole catalog. " +
        "Use get_product for the technical specs of one product.",
      inputSchema: {
        query: z
          .string()
          .optional()
          .describe('Words to look for, e.g. "rtx 4070" or "MSI". Omit to match every product.'),
        categorySlug: z
          .string()
          .optional()
          .describe('Only search this category, by its slug, e.g. "graphics-cards" (see list_categories).'),
        maxPriceEur: z.number().positive().optional().describe("Only products costing at most this many euros."),
        onlyAvailable: z.boolean().optional().describe("If true, only products that can be ordered right now."),
      },
      annotations: READ_ONLY,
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
          result.note = `The category "${categorySlug}" has no products. Call list_categories for the valid slugs.`;
        }
        return result;
      }),
  );

  server.registerTool(
    "get_product",
    {
      title: "Get product",
      description:
        "Get the full details of one PC Shop product by its id (e.g. \"gpu-1\", as returned by " +
        "search_products): name, manufacturer, description, price in euros, availability and all " +
        "technical specs.",
      inputSchema: {
        id: z.string().min(1).describe('Product id, e.g. "gpu-1".'),
      },
      annotations: READ_ONLY,
    },
    async ({ id }) =>
      runTool(async () => {
        try {
          const product = await fetchProduct(id);
          return {
            ...summarize(product),
            description: product.description.en,
            specs: product.specs.map((spec) => ({ name: spec.label.en, value: spec.value })),
          };
        } catch (error) {
          if (error instanceof ShopApiError && error.status === 404) {
            throw new ShopApiError(`No product with id "${id}". Use search_products to find valid ids.`, 404);
          }
          throw error;
        }
      }),
  );

  return server;
}

/** Runs a tool body and returns its result as JSON text, or any failure as an error the model can read. */
async function runTool(body: () => Promise<unknown>): Promise<CallToolResult> {
  try {
    return { content: [{ type: "text", text: JSON.stringify(await body(), null, 2) }] };
  } catch (error) {
    if (error instanceof ShopApiError) {
      return { content: [{ type: "text", text: error.message }], isError: true };
    }
    console.error(error);
    return {
      content: [{ type: "text", text: "Unexpected error in the MCP server. See its log for details." }],
      isError: true,
    };
  }
}
