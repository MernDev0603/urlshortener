"use client";

import { useMemo } from "react";

import { HomeView } from "@/components/HomeView";
import { apiClientFromEnv } from "@/lib/apiClientFromEnv";

export default function Home() {
  const client = useMemo(() => apiClientFromEnv(), []);
  return (
    <main className="min-h-full bg-zinc-50 dark:bg-zinc-950">
      <HomeView client={client} />
    </main>
  );
}
