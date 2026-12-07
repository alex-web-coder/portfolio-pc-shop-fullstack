import { Injectable, inject, signal } from '@angular/core';
import { TranslationService } from './translation.service';
import { TranslationKey } from './translations.data';

export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
}

const STORAGE_KEY = 'pc-shop.chat';
/** The backend keeps no history: the most recent messages go along with every question. */
const MESSAGES_SENT = 10;
export const MAX_QUESTION_LENGTH = 1000;

/**
 * The shopping assistant's conversation. Answers come from POST /api/chat as a
 * Server-Sent Events stream, read with fetch: HttpClient and EventSource can't
 * stream the response of a POST.
 */
@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly i18n = inject(TranslationService);

  private readonly messagesSignal = signal<ChatMessage[]>(readStoredMessages());
  private readonly isOpenSignal = signal(false);
  private readonly isAnsweringSignal = signal(false);
  private readonly errorSignal = signal<TranslationKey | null>(null);
  private abortController: AbortController | null = null;

  readonly messages = this.messagesSignal.asReadonly();
  readonly isOpen = this.isOpenSignal.asReadonly();
  readonly isAnswering = this.isAnsweringSignal.asReadonly();
  readonly error = this.errorSignal.asReadonly();

  open(): void {
    this.isOpenSignal.set(true);
  }

  close(): void {
    this.isOpenSignal.set(false);
  }

  toggle(): void {
    this.isOpenSignal.update((open) => !open);
  }

  /** Starts a new conversation, stopping an answer that is still streaming. */
  clear(): void {
    this.abortController?.abort();
    this.messagesSignal.set([]);
    this.errorSignal.set(null);
    persistMessages([]);
  }

  async send(question: string): Promise<void> {
    const content = question.trim().slice(0, MAX_QUESTION_LENGTH);
    if (!content || this.isAnsweringSignal()) return;

    this.errorSignal.set(null);
    this.messagesSignal.update((messages) => [...messages, { role: 'user', content }]);
    const request = {
      messages: this.messagesSignal().slice(-MESSAGES_SENT),
      language: this.i18n.language(),
    };
    this.messagesSignal.update((messages) => [...messages, { role: 'assistant', content: '' }]);
    this.isAnsweringSignal.set(true);
    const abortController = new AbortController();
    this.abortController = abortController;

    try {
      const response = await fetch('/api/chat', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'text/event-stream, application/problem+json',
        },
        body: JSON.stringify(request),
        signal: abortController.signal,
      });
      if (!response.ok || !response.body) {
        this.errorSignal.set(errorKeyFor(response.status));
      } else {
        await readEvents(response.body, (event, data) => {
          if (event === 'delta') this.appendToAnswer(JSON.parse(data).text);
          if (event === 'error') this.errorSignal.set('chat.error.generic');
        });
      }
    } catch {
      if (!abortController.signal.aborted) this.errorSignal.set('chat.error.generic');
    } finally {
      this.isAnsweringSignal.set(false);
      this.abortController = null;
      // An answer that never got any text is dropped; the error message says why.
      this.messagesSignal.update((messages) => messages.filter((message) => message.content !== ''));
      persistMessages(this.messagesSignal());
    }
  }

  private appendToAnswer(text: string): void {
    this.messagesSignal.update((messages) => {
      const last = messages[messages.length - 1];
      return [...messages.slice(0, -1), { ...last, content: last.content + text }];
    });
  }
}

/** Reads a Server-Sent Events stream and calls onEvent for every complete event. */
async function readEvents(
  body: ReadableStream<Uint8Array>,
  onEvent: (event: string, data: string) => void,
): Promise<void> {
  const reader = body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  for (;;) {
    const { value, done } = await reader.read();
    if (done) return;
    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n');
    // Events end with a blank line; the last part may still be incomplete.
    const blocks = buffer.split('\n\n');
    buffer = blocks.pop() ?? '';
    for (const block of blocks) {
      let event = 'message';
      const data: string[] = [];
      for (const line of block.split('\n')) {
        if (line.startsWith('event:')) event = line.slice(6).trim();
        if (line.startsWith('data:')) data.push(line.slice(5).replace(/^ /, ''));
      }
      onEvent(event, data.join('\n'));
    }
  }
}

function errorKeyFor(status: number): TranslationKey {
  if (status === 429) return 'chat.error.busy';
  if (status === 503) return 'chat.error.unavailable';
  return 'chat.error.generic';
}

function readStoredMessages(): ChatMessage[] {
  try {
    const stored = JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? '[]');
    return Array.isArray(stored) ? stored : [];
  } catch {
    return [];
  }
}

function persistMessages(messages: ChatMessage[]): void {
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(messages));
  } catch {
    // Storage can be unavailable (private browsing); the conversation then lasts until reload.
  }
}
