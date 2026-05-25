import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { UrlList } from "./UrlList";
import type { ShortUrl } from "@/lib/api";

const sample: ShortUrl[] = [
  {
    alias: "first",
    fullUrl: "https://first.com",
    shortUrl: "http://localhost:8080/first",
  },
  {
    alias: "second",
    fullUrl: "https://second.com/path",
    shortUrl: "http://localhost:8080/second",
  },
];

describe("<UrlList />", () => {
  it("renders an empty state when there are no urls", () => {
    render(<UrlList urls={[]} onDelete={vi.fn()} />);

    expect(screen.getByText(/no shortened urls yet/i)).toBeInTheDocument();
  });

  it("renders one row per url with the alias, full url and short url", () => {
    render(<UrlList urls={sample} onDelete={vi.fn()} />);

    const rows = screen.getAllByRole("listitem");
    expect(rows).toHaveLength(2);

    const firstRow = within(rows[0]);
    expect(firstRow.getByText("first")).toBeInTheDocument();
    expect(firstRow.getByText("https://first.com")).toBeInTheDocument();
    expect(
      firstRow.getByRole("link", { name: "http://localhost:8080/first" }),
    ).toHaveAttribute("href", "http://localhost:8080/first");
  });

  it("calls onDelete with the alias of the row's delete button", async () => {
    const user = userEvent.setup();
    const onDelete = vi.fn();
    render(<UrlList urls={sample} onDelete={onDelete} />);

    const rows = screen.getAllByRole("listitem");
    await user.click(within(rows[1]).getByRole("button", { name: /delete/i }));

    expect(onDelete).toHaveBeenCalledWith("second");
  });

  it("displays a loading message when loading", () => {
    render(<UrlList urls={[]} onDelete={vi.fn()} loading />);

    expect(screen.getByText(/loading/i)).toBeInTheDocument();
  });

  it("displays an error message when error is provided", () => {
    render(
      <UrlList urls={[]} onDelete={vi.fn()} error="something went wrong" />,
    );

    expect(screen.getByText("something went wrong")).toBeInTheDocument();
  });
});
