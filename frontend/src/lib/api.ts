/**
 * Typed client for the URL Shortener REST API.
 *
 * All non-2xx responses are surfaced as {@link ApiError}, which carries
 * the HTTP status and a human-readable message extracted from the
 * server's ApiError envelope (or a generic fallback if the body is
 * unreadable).
 */

export interface ShortenInput {
  fullUrl: string;
  customAlias?: string;
}

export interface ShortenResult {
  shortUrl: string;
}

export interface ShortUrl {
  alias: string;
  fullUrl: string;
  shortUrl: string;
}

export interface ApiClient {
  shorten(input: ShortenInput): Promise<ShortenResult>;
  list(): Promise<ShortUrl[]>;
  remove(alias: string): Promise<void>;
}

export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

interface ServerError {
  message?: string;
  error?: string;
  details?: string[];
}

async function readError(response: Response): Promise<ApiError> {
  let message = `Request failed with status ${response.status}`;
  try {
    const contentType = response.headers.get("content-type") ?? "";
    if (contentType.includes("application/json")) {
      const body = (await response.json()) as ServerError;
      const details = body.details?.length ? ` (${body.details.join(", ")})` : "";
      message = `${body.message ?? body.error ?? message}${details}`;
    } else {
      const text = await response.text();
      if (text.trim().length > 0) {
        message = text;
      }
    }
  } catch {
    // Fall back to the generic status-based message.
  }
  return new ApiError(response.status, message);
}

export function createApiClient(baseUrl: string): ApiClient {
  const root = baseUrl.replace(/\/+$/, "");

  return {
    async shorten({ fullUrl, customAlias }: ShortenInput): Promise<ShortenResult> {
      const trimmedAlias = customAlias?.trim();
      const body: ShortenInput = { fullUrl };
      if (trimmedAlias) {
        body.customAlias = trimmedAlias;
      }
      const response = await fetch(`${root}/shorten`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      if (!response.ok) throw await readError(response);
      return (await response.json()) as ShortenResult;
    },

    async list(): Promise<ShortUrl[]> {
      const response = await fetch(`${root}/urls`, { method: "GET" });
      if (!response.ok) throw await readError(response);
      return (await response.json()) as ShortUrl[];
    },

    async remove(alias: string): Promise<void> {
      const response = await fetch(`${root}/${encodeURIComponent(alias)}`, {
        method: "DELETE",
      });
      if (!response.ok) throw await readError(response);
    },
  };
}
