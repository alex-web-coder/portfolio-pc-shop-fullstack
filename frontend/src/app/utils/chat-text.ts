/** A piece of an assistant answer: plain text, or a link to a page inside the shop. */
export interface ChatTextPart {
  text: string;
  path?: string;
}

const MARKDOWN_LINK = /\[([^\]]+)\]\(([^)\s]+)\)/g;

/**
 * Splits an answer into text and internal links. The model writes product links as
 * Markdown, e.g. [RTX 4070](/components/graphics-cards/gpu-1). Only paths inside the
 * shop become links; anything else, external URLs included, stays plain text. The
 * template renders every part with interpolation, so no HTML from the model is ever
 * inserted into the page.
 */
export function parseChatText(text: string): ChatTextPart[] {
  const parts: ChatTextPart[] = [];
  let lastIndex = 0;
  for (const match of text.matchAll(MARKDOWN_LINK)) {
    const [whole, label, target] = match;
    if (match.index > lastIndex) parts.push({ text: text.slice(lastIndex, match.index) });
    parts.push(isShopPath(target) ? { text: label, path: target } : { text: whole });
    lastIndex = match.index + whole.length;
  }
  if (lastIndex < text.length) parts.push({ text: text.slice(lastIndex) });
  return parts;
}

function isShopPath(target: string): boolean {
  return target.startsWith('/') && !target.startsWith('//');
}
