import {
  afterAll,
  afterEach,
  beforeAll,
  beforeEach,
  describe,
  expect,
  it,
} from "vitest";
import { http, HttpResponse } from "msw";
import { setupServer } from "msw/node";

import {
  ApiError,
  createApiClient,
  type ApiClient,
} from "./api";

const baseUrl = "http://api.test";
const server = setupServer();
let client: ApiClient;

beforeAll(() => {
  server.listen({ onUnhandledRequest: "error" });
});

beforeEach(() => {
  client = createApiClient(baseUrl);
});

afterEach(() => {
  server.resetHandlers();
});

afterAll(() => {
  server.close();
});

describe("createApiClient", () => {
  describe("shorten", () => {
    it("posts the full url to /shorten and returns the short url", async () => {
      let receivedBody: unknown = null;
      server.use(
        http.post(`${baseUrl}/shorten`, async ({ request }) => {
          receivedBody = await request.json();
          return HttpResponse.json(
            { shortUrl: "http://api.test/abc1234" },
            { status: 201 },
          );
        }),
      );

      const result = await client.shorten({ fullUrl: "https://example.com" });

      expect(result).toEqual({ shortUrl: "http://api.test/abc1234" });
      expect(receivedBody).toEqual({ fullUrl: "https://example.com" });
    });

    it("includes customAlias when provided", async () => {
      let receivedBody: unknown = null;
      server.use(
        http.post(`${baseUrl}/shorten`, async ({ request }) => {
          receivedBody = await request.json();
          return HttpResponse.json(
            { shortUrl: "http://api.test/my-alias" },
            { status: 201 },
          );
        }),
      );

      await client.shorten({
        fullUrl: "https://example.com",
        customAlias: "my-alias",
      });

      expect(receivedBody).toEqual({
        fullUrl: "https://example.com",
        customAlias: "my-alias",
      });
    });

    it("omits customAlias when blank or empty", async () => {
      let receivedBody: unknown = null;
      server.use(
        http.post(`${baseUrl}/shorten`, async ({ request }) => {
          receivedBody = await request.json();
          return HttpResponse.json(
            { shortUrl: "http://api.test/abc1234" },
            { status: 201 },
          );
        }),
      );

      await client.shorten({
        fullUrl: "https://example.com",
        customAlias: "   ",
      });

      expect(receivedBody).toEqual({ fullUrl: "https://example.com" });
    });

    it("throws ApiError with the server message on 400", async () => {
      server.use(
        http.post(`${baseUrl}/shorten`, () =>
          HttpResponse.json(
            {
              status: 400,
              error: "Bad Request",
              message: "Alias 'taken' is already taken",
            },
            { status: 400 },
          ),
        ),
      );

      await expect(
        client.shorten({
          fullUrl: "https://example.com",
          customAlias: "taken",
        }),
      ).rejects.toMatchObject({
        name: "ApiError",
        status: 400,
        message: "Alias 'taken' is already taken",
      });
    });

    it("throws ApiError with a fallback message when body is unreadable", async () => {
      server.use(
        http.post(`${baseUrl}/shorten`, () =>
          new HttpResponse("oops", { status: 500 }),
        ),
      );

      await expect(
        client.shorten({ fullUrl: "https://example.com" }),
      ).rejects.toMatchObject({
        name: "ApiError",
        status: 500,
      });
    });
  });

  describe("list", () => {
    it("returns the array of short urls from /urls", async () => {
      server.use(
        http.get(`${baseUrl}/urls`, () =>
          HttpResponse.json([
            { alias: "a", fullUrl: "https://a.com", shortUrl: "http://api.test/a" },
            { alias: "b", fullUrl: "https://b.com", shortUrl: "http://api.test/b" },
          ]),
        ),
      );

      const urls = await client.list();

      expect(urls).toHaveLength(2);
      expect(urls[0].alias).toBe("a");
      expect(urls[1].shortUrl).toBe("http://api.test/b");
    });

    it("throws ApiError on non-2xx", async () => {
      server.use(
        http.get(`${baseUrl}/urls`, () =>
          HttpResponse.json(
            { status: 500, error: "Internal Server Error", message: "boom" },
            { status: 500 },
          ),
        ),
      );

      await expect(client.list()).rejects.toMatchObject({
        name: "ApiError",
        status: 500,
        message: "boom",
      });
    });
  });

  describe("remove", () => {
    it("issues DELETE /{alias} and resolves on 204", async () => {
      let called = false;
      server.use(
        http.delete(`${baseUrl}/my-alias`, () => {
          called = true;
          return new HttpResponse(null, { status: 204 });
        }),
      );

      await expect(client.remove("my-alias")).resolves.toBeUndefined();
      expect(called).toBe(true);
    });

    it("throws ApiError on 404", async () => {
      server.use(
        http.delete(`${baseUrl}/missing`, () =>
          HttpResponse.json(
            { status: 404, error: "Not Found", message: "not here" },
            { status: 404 },
          ),
        ),
      );

      await expect(client.remove("missing")).rejects.toMatchObject({
        name: "ApiError",
        status: 404,
      });
    });
  });

  describe("ApiError", () => {
    it("is an Error subclass with status and message", () => {
      const err = new ApiError(400, "bad");
      expect(err).toBeInstanceOf(Error);
      expect(err.name).toBe("ApiError");
      expect(err.status).toBe(400);
      expect(err.message).toBe("bad");
    });
  });
});
