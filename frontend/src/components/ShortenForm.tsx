"use client";

import { FormEvent, useState } from "react";

import type { ShortenInput } from "@/lib/api";

export interface ShortenFormProps {
  onSubmit: (input: ShortenInput) => Promise<void> | void;
  error?: string | null;
  submitting?: boolean;
}

export function ShortenForm({
  onSubmit,
  error,
  submitting = false,
}: ShortenFormProps) {
  const [fullUrl, setFullUrl] = useState("");
  const [customAlias, setCustomAlias] = useState("");
  const [validationError, setValidationError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedUrl = fullUrl.trim();
    const trimmedAlias = customAlias.trim();

    if (!trimmedUrl) {
      setValidationError("Full URL is required.");
      return;
    }
    setValidationError(null);

    const input: ShortenInput = { fullUrl: trimmedUrl };
    if (trimmedAlias) {
      input.customAlias = trimmedAlias;
    }

    try {
      await onSubmit(input);
      setFullUrl("");
      setCustomAlias("");
    } catch {
      // The parent owns the error display; we keep the inputs so the
      // user can fix and retry.
    }
  }

  const errorMessage = validationError ?? error ?? null;

  return (
    <form
      onSubmit={handleSubmit}
      className="flex flex-col gap-4 rounded-2xl border border-zinc-200 bg-white p-6 shadow-sm dark:border-zinc-800 dark:bg-zinc-900"
      noValidate
    >
      <div className="flex flex-col gap-2">
        <label
          htmlFor="full-url"
          className="text-sm font-medium text-zinc-800 dark:text-zinc-200"
        >
          Full URL
        </label>
        <input
          id="full-url"
          type="url"
          value={fullUrl}
          onChange={(e) => setFullUrl(e.target.value)}
          placeholder="https://example.com/very/long/url"
          className="rounded-lg border border-zinc-300 bg-white px-3 py-2 text-base text-zinc-900 outline-none focus:border-zinc-500 dark:border-zinc-700 dark:bg-zinc-950 dark:text-zinc-100"
          autoComplete="off"
          spellCheck={false}
        />
      </div>

      <div className="flex flex-col gap-2">
        <label
          htmlFor="custom-alias"
          className="text-sm font-medium text-zinc-800 dark:text-zinc-200"
        >
          Custom alias <span className="text-zinc-500">(optional)</span>
        </label>
        <input
          id="custom-alias"
          type="text"
          value={customAlias}
          onChange={(e) => setCustomAlias(e.target.value)}
          placeholder="my-custom-alias"
          className="rounded-lg border border-zinc-300 bg-white px-3 py-2 text-base text-zinc-900 outline-none focus:border-zinc-500 dark:border-zinc-700 dark:bg-zinc-950 dark:text-zinc-100"
          autoComplete="off"
          spellCheck={false}
        />
      </div>

      {errorMessage ? (
        <p
          role="alert"
          className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-950/40 dark:text-red-300"
        >
          {errorMessage}
        </p>
      ) : null}

      <button
        type="submit"
        disabled={submitting}
        className="self-start rounded-full bg-zinc-900 px-5 py-2 text-sm font-medium text-white transition-colors hover:bg-zinc-700 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-50 dark:text-zinc-900 dark:hover:bg-zinc-200"
      >
        {submitting ? "Shortening..." : "Shorten"}
      </button>
    </form>
  );
}
