// Text, price and availability filtering. The backend can only filter by category,
// so the rest happens here. Pure functions: no I/O, easy to read and to test.

import type { Product } from "./shopApi.js";

export const MAX_RESULTS = 20;

export interface SearchFilters {
  query?: string;
  maxPriceEur?: number;
  onlyAvailable?: boolean;
}

/** The compact form the model gets in a result list. */
export interface ProductSummary {
  id: string;
  categorySlug: string;
  name: string;
  manufacturer: string;
  priceEur: number;
  available: boolean;
}

/** Keeps the products that match every given filter, in the API's display order. */
export function filterProducts(products: Product[], filters: SearchFilters): Product[] {
  const words = (filters.query ?? "").toLowerCase().split(/\s+/).filter(Boolean);
  const maxPriceCents = filters.maxPriceEur === undefined ? undefined : Math.round(filters.maxPriceEur * 100);

  return products.filter((product) => {
    if (filters.onlyAvailable && !product.available) return false;
    if (maxPriceCents !== undefined && product.priceCents > maxPriceCents) return false;
    const text = searchableText(product);
    return words.every((word) => text.includes(word));
  });
}

export function summarize(product: Product): ProductSummary {
  return {
    id: product.id,
    categorySlug: product.categorySlug,
    name: product.name.en,
    manufacturer: product.manufacturer,
    priceEur: product.priceCents / 100,
    available: product.available,
  };
}

/** Name, manufacturer and description in both languages, lower-cased. */
function searchableText(product: Product): string {
  return [
    product.name.en,
    product.name.de,
    product.manufacturer,
    product.description.en,
    product.description.de,
  ]
    .join(" ")
    .toLowerCase();
}
