// Thin client for the shop's REST API. Every failure becomes a ShopApiError whose
// message is written for the model, so a tool can pass it on as it is.

export const BASE_URL = (process.env.SHOP_API_URL ?? "http://localhost:8080").replace(/\/+$/, "");
const TIMEOUT_MS = 10_000;

/** Text in both shop languages. */
export interface LocalizedText {
  de: string;
  en: string;
}

export interface ProductSpec {
  key: string;
  label: LocalizedText;
  value: string;
}

export interface Product {
  id: string;
  categorySlug: string;
  name: LocalizedText;
  description: LocalizedText;
  manufacturer: string;
  priceCents: number;
  imageUrl?: string;
  available: boolean;
  specs: ProductSpec[];
}

export class ShopApiError extends Error {
  constructor(message: string, readonly status?: number) {
    super(message);
  }
}

/** GETs a path of the shop API and returns the parsed JSON body. */
export async function getJson<T>(path: string): Promise<T> {
  const url = BASE_URL + path;
  let response: Response;
  try {
    response = await fetch(url, {
      headers: { Accept: "application/json" },
      signal: AbortSignal.timeout(TIMEOUT_MS),
    });
  } catch (error) {
    throw networkError(error);
  }

  if (response.status === 404) {
    throw new ShopApiError(`The shop API found nothing at ${path}.`, 404);
  }
  if (response.status === 429) {
    const retryAfter = response.headers.get("Retry-After");
    const wait = retryAfter ? ` Try again in ${retryAfter} seconds.` : " Try again later.";
    throw new ShopApiError(`The shop API is rate limiting requests.${wait}`, 429);
  }
  if (!response.ok) {
    throw new ShopApiError(`The shop API answered ${response.status} for ${path}.`, response.status);
  }

  try {
    return (await response.json()) as T;
  } catch (error) {
    // The timeout also covers reading the body.
    throw networkError(error);
  }
}

export interface Category {
  id: string;
  slug: string;
  name: LocalizedText;
  filterSpecKey?: string;
  imageUrl?: string;
}

export function fetchCategories(): Promise<Category[]> {
  return getJson<Category[]>("/api/categories");
}

/** Lists all products, or those of one category. */
export function fetchProducts(categorySlug?: string): Promise<Product[]> {
  const query = categorySlug ? `?${new URLSearchParams({ categorySlug })}` : "";
  return getJson<Product[]>(`/api/products${query}`);
}

export function fetchProduct(id: string): Promise<Product> {
  return getJson<Product>(`/api/products/${encodeURIComponent(id)}`);
}

function networkError(error: unknown): ShopApiError {
  if (error instanceof DOMException && error.name === "TimeoutError") {
    return new ShopApiError(`The shop API at ${BASE_URL} did not answer within ${TIMEOUT_MS / 1000} seconds.`);
  }
  if (error instanceof SyntaxError) {
    return new ShopApiError("The shop API sent a response that is not valid JSON.");
  }
  return new ShopApiError(`Cannot reach the shop API at ${BASE_URL}. Is the backend running?`);
}
