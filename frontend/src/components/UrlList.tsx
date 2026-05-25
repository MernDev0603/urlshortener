"use client";

import { useState } from "react";

import type { ShortUrl } from "@/lib/api";

export interface UrlListProps {
  urls: ShortUrl[];
  onDelete: (alias: string) => Promise<void> | void;
  loading?: boolean;
  error?: string | null;
}

export function UrlList({
  urls,
  onDelete,
  loading = false,
  error = null,
}: UrlListProps) {
  return (
    <section className="flex flex-col gap-3">
      <h2 className="text-lg font-semibold text-zinc-900 dark:text-zinc-100">
        Shortened URLs
      </h2>

      {error ? (
        <p
          role="alert"
          className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-950/40 dark:text-red-300"
        >
          {error}
        </p>
      ) : null}

      {loading ? (
        <p className="text-sm text-zinc-500">Loading...</p>
      ) : urls.length === 0 ? (
        <p className="text-sm text-zinc-500">
          No shortened URLs yet. Use the form above to create your first one.
        </p>
      ) : (
        <ul className="flex flex-col divide-y divide-zinc-200 overflow-hidden rounded-2xl border border-zinc-200 bg-white dark:divide-zinc-800 dark:border-zinc-800 dark:bg-zinc-900">
          {urls.map((url) => (
            <UrlRow key={url.alias} url={url} onDelete={onDelete} />
          ))}
        </ul>
      )}
    </section>
  );
}

interface UrlRowProps {
  url: ShortUrl;
  onDelete: (alias: string) => Promise<void> | void;
}

function UrlRow({ url, onDelete }: UrlRowProps) {
  const [copied, setCopied] = useState(false);

  async function handleCopy() {
    try {
      await navigator.clipboard?.writeText(url.shortUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {
      // Clipboard may be unavailable; ignore.
    }
  }

  return (
    <li className="flex flex-col gap-2 px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
      <div className="flex min-w-0 flex-col gap-0.5">
        <span className="font-mono text-sm text-zinc-900 dark:text-zinc-100">
          {url.alias}
        </span>
        <a
          href={url.shortUrl}
          target="_blank"
          rel="noreferrer"
          className="truncate text-sm text-blue-600 hover:underline dark:text-blue-400"
        >
          {url.shortUrl}
        </a>
        <span className="truncate text-xs text-zinc-500" title={url.fullUrl}>
          {url.fullUrl}
        </span>
      </div>
      <div className="flex shrink-0 gap-2">
        <button
          type="button"
          onClick={handleCopy}
          className="rounded-full border border-zinc-300 px-3 py-1 text-xs font-medium text-zinc-800 hover:bg-zinc-100 dark:border-zinc-700 dark:text-zinc-200 dark:hover:bg-zinc-800"
        >
          {copied ? "Copied" : "Copy"}
        </button>
        <button
          type="button"
          onClick={() => onDelete(url.alias)}
          className="rounded-full border border-red-200 bg-red-50 px-3 py-1 text-xs font-medium text-red-700 hover:bg-red-100 dark:border-red-900 dark:bg-red-950/40 dark:text-red-300 dark:hover:bg-red-900/40"
        >
          Delete
        </button>
      </div>
    </li>
  );
}
