import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { ShortenForm } from "./ShortenForm";

describe("<ShortenForm />", () => {
  it("submits the trimmed full url and custom alias", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<ShortenForm onSubmit={onSubmit} />);

    await user.type(
      screen.getByLabelText(/full url/i),
      "  https://example.com/path  ",
    );
    await user.type(screen.getByLabelText(/custom alias/i), "  my-alias  ");
    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(onSubmit).toHaveBeenCalledWith({
      fullUrl: "https://example.com/path",
      customAlias: "my-alias",
    });
  });

  it("submits without customAlias when the alias field is empty", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<ShortenForm onSubmit={onSubmit} />);

    await user.type(screen.getByLabelText(/full url/i), "https://example.com");
    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(onSubmit).toHaveBeenCalledWith({
      fullUrl: "https://example.com",
    });
  });

  it("does not submit when full url is empty", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();
    render(<ShortenForm onSubmit={onSubmit} />);

    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(onSubmit).not.toHaveBeenCalled();
    expect(screen.getByText(/full url is required/i)).toBeInTheDocument();
  });

  it("displays the externally provided error message", () => {
    render(
      <ShortenForm
        onSubmit={vi.fn()}
        error="Alias 'taken' is already taken"
      />,
    );

    expect(
      screen.getByText("Alias 'taken' is already taken"),
    ).toBeInTheDocument();
  });

  it("disables the submit button while submitting", () => {
    render(<ShortenForm onSubmit={vi.fn()} submitting />);

    expect(screen.getByRole("button", { name: /shortening/i })).toBeDisabled();
  });

  it("clears the inputs after a successful submit", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<ShortenForm onSubmit={onSubmit} />);

    const fullUrlInput = screen.getByLabelText(/full url/i) as HTMLInputElement;
    const aliasInput = screen.getByLabelText(/custom alias/i) as HTMLInputElement;

    await user.type(fullUrlInput, "https://example.com");
    await user.type(aliasInput, "my-alias");
    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(fullUrlInput.value).toBe("");
    expect(aliasInput.value).toBe("");
  });

  it("keeps inputs intact when onSubmit throws", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn().mockRejectedValue(new Error("nope"));
    render(<ShortenForm onSubmit={onSubmit} />);

    const fullUrlInput = screen.getByLabelText(/full url/i) as HTMLInputElement;
    await user.type(fullUrlInput, "https://example.com");
    await user.click(screen.getByRole("button", { name: /shorten/i }));

    expect(fullUrlInput.value).toBe("https://example.com");
  });
});
