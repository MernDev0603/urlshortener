"use client";

import { useCallback, useEffect, useState } from "react";

import { ApiError, type ApiClient, type ShortenInput, type ShortUrl } from "@/lib/api";
import { ShortenForm } from "./ShortenForm";
import { UrlList } from "./UrlList";

export interface HomeViewProps {
  client: ApiClient;
}

export function HomeView({ client }: HomeViewProps) {
  const [urls, setUrls] = useState<ShortUrl[]>([]);
  const [listLoading, setListLoading] = useState(true);
  const [listError, setListError] = useState<string | null>(null);

  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    setListLoading(true);
    setListError(null);
    try {
      const next = await client.list();
      setUrls(next);
    } catch (err) {
      setListError(toMessage(err));
    } finally {
      setListLoading(false);
    }
  }, [client]);

  // Initial load. We do the fetch inside an async IIFE so React doesn't see
  // a synchronous setState in the effect body (which the React 19 lint rule
  // flags). The `cancelled` flag avoids state updates after unmount.
  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const next = await client.list();
        if (!cancelled) setUrls(next);
      } catch (err) {
        if (!cancelled) setListError(toMessage(err));
      } finally {
        if (!cancelled) setListLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [client]);

  async function handleSubmit(input: ShortenInput) {
    setFormError(null);
    setSubmitting(true);
    try {
      await client.shorten(input);
      await refresh();
    } catch (err) {
      setFormError(toMessage(err));
      throw err;
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(alias: string) {
    setListError(null);
    try {
      await client.remove(alias);
      await refresh();
    } catch (err) {
      setListError(toMessage(err));
    }
  }

  return (
    <div className="mx-auto flex w-full max-w-2xl flex-col gap-8 px-6 py-12">
      <header className="flex flex-col gap-2">
        <h1 className="text-3xl font-semibold tracking-tight text-zinc-900 dark:text-zinc-50">
          URL Shortener
        </h1>
        <p className="text-sm text-zinc-600 dark:text-zinc-400">
          Paste a long URL, optionally pick a custom alias, and get a tidy
          short link you can share.
        </p>
      </header>

      <ShortenForm
        onSubmit={handleSubmit}
        error={formError}
        submitting={submitting}
      />

      <UrlList
        urls={urls}
        onDelete={handleDelete}
        loading={listLoading && urls.length === 0}
        error={listError}
      />
    </div>
  );
}

function toMessage(err: unknown): string {
  if (err instanceof ApiError) return err.message;
  if (err instanceof Error) return err.message;
  return "Unexpected error";
}
