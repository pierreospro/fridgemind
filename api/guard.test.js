import assert from "node:assert/strict";
import test from "node:test";
import { headerValue, rejectIfUnauthenticated } from "./guard.js";

function rawNodeRequest(headers) {
  return { headers, socket: { remoteAddress: "203.0.113.7" } };
}

function fakeRes() {
  const res = {
    statusCode: 0,
    payload: null,
    status(code) { this.statusCode = code; return this; },
    json(body) { this.payload = body; return this; },
    setHeader() {}
  };
  return res;
}

test("headerValue reads raw Node request headers", () => {
  const req = rawNodeRequest({ "x-fridgemind-token": "abc123" });
  assert.equal(headerValue(req, "X-FridgeMind-Token"), "abc123");
});

test("rejectIfUnauthenticated accepts raw Node requests without req.get", (t) => {
  const previous = process.env.FRIDGEMIND_APP_TOKEN;
  process.env.FRIDGEMIND_APP_TOKEN = "secret-token";
  t.after(() => {
    if (previous === undefined) delete process.env.FRIDGEMIND_APP_TOKEN;
    else process.env.FRIDGEMIND_APP_TOKEN = previous;
  });

  const ok = fakeRes();
  assert.equal(rejectIfUnauthenticated(rawNodeRequest({ "x-fridgemind-token": "secret-token" }), ok), false);
  assert.equal(ok.statusCode, 0);

  const bad = fakeRes();
  assert.equal(rejectIfUnauthenticated(rawNodeRequest({ "x-fridgemind-token": "wrong" }), bad), true);
  assert.equal(bad.statusCode, 401);

  const missing = fakeRes();
  assert.equal(rejectIfUnauthenticated(rawNodeRequest({}), missing), true);
  assert.equal(missing.statusCode, 401);
});
