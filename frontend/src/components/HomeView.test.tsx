import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { HomeView } from "./HomeView";
import { ApiError, type ApiClient, type ShortUrl } from "@/lib/api";

function makeClient(overrides: Partial<ApiClient> = {}): ApiClient {
  return {
    shorten: vi.fn().mockResolvedValue({ shortUrl: "" }),
    list: vi.fn().mockResolvedValue([] as ShortUrl[]),
    remove: vi.fn().mockResolvedValue(undefined),
    ...overrides,
  };
}

describe("<HomeView />", () => {
  it("loads the existing urls on mount", async () => {
    const list = vi.fn().mockResolvedValue([
      { alias: "a", fullUrl: "https://a.com", shortUrl: "http://h/a" },
    ]);
    render(<HomeView client={makeClient({ list })} />);

    expect(await screen.findByText("a")).toBeInTheDocument();
    expect(list).toHaveBeenCalledTimes(1);
  });

  it("submits the form, then refreshes the list", async () => {
    const user = userEvent.setup();
    const shorten = vi
      .fn()
      .mockResolvedValue({ shortUrl: "http://h/new" });
    const list = vi
      .fn()
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        { alias: "new", fullUrl: "https://new.com", shortUrl: "http://h/new" },
      ]);
    render(<HomeView client={makeClient({ shorten, list })} />);

    await screen.findByText(/no shortened urls yet/i);

    await user.type(screen.getByLabelText(/full url/i), "https://new.com");
    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(await screen.findByText("new")).toBeInTheDocument();
    expect(shorten).toHaveBeenCalledWith({ fullUrl: "https://new.com" });
    expect(list).toHaveBeenCalledTimes(2);
  });

  it("displays the form error returned by the api", async () => {
    const user = userEvent.setup();
    const shorten = vi
      .fn()
      .mockRejectedValue(new ApiError(400, "Alias 'taken' is already taken"));
    render(<HomeView client={makeClient({ shorten })} />);

    await user.type(screen.getByLabelText(/full url/i), "https://x.com");
    await user.type(screen.getByLabelText(/custom alias/i), "taken");
    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(
      await screen.findByText("Alias 'taken' is already taken"),
    ).toBeInTheDocument();
  });

  it("removes a url from the list when delete succeeds", async () => {
    const user = userEvent.setup();
    const remove = vi.fn().mockResolvedValue(undefined);
    const list = vi
      .fn()
      .mockResolvedValueOnce([
        { alias: "doomed", fullUrl: "https://x.com", shortUrl: "http://h/doomed" },
      ])
      .mockResolvedValueOnce([]);
    render(<HomeView client={makeClient({ remove, list })} />);

    await screen.findByText("doomed");
    await user.click(screen.getByRole("button", { name: /delete/i }));

    expect(remove).toHaveBeenCalledWith("doomed");
    await waitFor(() => {
      expect(screen.queryByText("doomed")).not.toBeInTheDocument();
    });
    expect(screen.getByText(/no shortened urls yet/i)).toBeInTheDocument();
  });

  it("shows a list error when the initial fetch fails", async () => {
    const list = vi.fn().mockRejectedValue(new ApiError(500, "boom"));
    render(<HomeView client={makeClient({ list })} />);

    expect(await screen.findByText("boom")).toBeInTheDocument();
  });

  it("shows a list error when delete fails", async () => {
    const user = userEvent.setup();
    const list = vi.fn().mockResolvedValue([
      { alias: "x", fullUrl: "https://x.com", shortUrl: "http://h/x" },
    ]);
    const remove = vi.fn().mockRejectedValue(new ApiError(404, "not here"));
    render(<HomeView client={makeClient({ list, remove })} />);

    await screen.findByText("x");
    await user.click(screen.getByRole("button", { name: /delete/i }));

    expect(await screen.findByText("not here")).toBeInTheDocument();
  });
});
