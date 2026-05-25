import { createApiClient } from "./api";

/**
 * Builds the {@link ApiClient} for the running browser app from the
 * NEXT_PUBLIC_API_BASE_URL env var (falling back to the same-origin
 * empty string, which makes fetches go to the current host).
 */
export function apiClientFromEnv() {
  const baseUrl = process.env.NEXT_PUBLIC_API_BASE_URL ?? "";
  return createApiClient(baseUrl);
}
