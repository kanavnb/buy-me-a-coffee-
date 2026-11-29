# Buy Me a Coffee

[![CI](https://github.com/kanavnb/buy-me-a-coffee-/actions/workflows/ci.yml/badge.svg)](https://github.com/kanavnb/buy-me-a-coffee-/actions/workflows/ci.yml)

Creators get a public page (`/c/{name}`) where fans buy them a coffee with a short message. The payment goes
through a payment provider that confirms it with a **signed webhook**, just as Stripe or a local acquirer would.
Here the provider is simulated, so no real money moves.

**Stack:** Java 21 · Spring Boot 3.5 · Spring MVC + Thymeleaf (server-rendered) · Spring Security (form login,
CSRF) · Spring Data JPA · PostgreSQL · Flyway · JUnit 5 + MockMvc · Docker Compose · GitHub Actions

## Run it

```bash
docker compose up --build
```

Open http://localhost:8082, create a page and open it in a private window to support yourself.

Tests (H2 with the same Flyway migrations):

```bash
./mvnw test
```

## How a payment works

```
Supporter ── form ──▶ /c/{slug}/support ──▶ Support (PENDING, random checkout token)
                                                │ redirect
                                                ▼
                               Payment provider page (/checkout/{token}, simulated)
                                                │ signed JSON event
                                                ▼
                     POST /api/payments/webhook  ──▶  verify HMAC ──▶ apply once ──▶ PAID / FAILED
```

The webhook endpoint accepts events from anyone on the internet, so it trusts nothing:

- **Signature.** `X-Signature` must be an HMAC-SHA256 of the raw body, computed with the shared
  `WEBHOOK_SECRET`. The comparison runs in constant time. A wrong or missing signature gets `401`.
- **Idempotency.** Providers retry deliveries. Every `eventId` is stored in `processed_webhook_events`
  (primary key), so a retried event is acknowledged with `200 DUPLICATE` and never counted twice.
- **Amount check.** The charged amount and currency must match the amount fixed when the support was created.
  Otherwise the event gets `422` and the support stays pending.
- **One-way status.** Only a `PENDING` support can change status, so a late "failed" event cannot undo a payment.
- **No guessable ids.** The provider only ever sees a random 192-bit checkout token, never the database id.

The simulated provider (`MockPaymentProvider`) builds and signs the same JSON a real provider would and
pushes it through the same verification code as the HTTP endpoint. Connecting a real provider only means
replacing that class and the checkout redirect.

## Features

- Sign up with a custom page address (lowercase letters, digits and dashes; reserved words blocked).
  You are logged in immediately.
- Public page: bio, supporter count, monthly goal progress, recent supporters and their messages.
- Supporters choose 1–5 coffees, add a message and can mark it private, so only the creator sees it.
- Dashboard: total earned, this month (Asia/Bishkek calendar), supporters, coffees, paged list of all
  messages, page settings (name, bio, price, monthly goal).
- A support's price is fixed when it's created, so changing your coffee price later doesn't affect pending payments.

## Security notes

- Session-based login with Spring Security. Every form carries a CSRF token. The webhook is the only route
  without CSRF, because it is called by a server and authenticated by its signature instead.
- A Content Security Policy forbids inline scripts and styles, and the app uses neither.
- Passwords are hashed with BCrypt, and the session id changes on login.
- Thymeleaf escapes all output, so supporter messages cannot inject HTML.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | local `coffee` DB | PostgreSQL |
| `WEBHOOK_SECRET` | dev-only value | Shared secret with the payment provider |

## Structure

```
src/main/java/kg/coffee
├── config/       Spring Security
├── controller/   pages (home, creator page, checkout, dashboard) and the webhook endpoint
├── payment/      signer, webhook receiver, idempotent processing, simulated provider
├── service/      creators, supports, stats
├── repository/   Spring Data JPA
├── entity/       Creator, Support, ProcessedWebhookEvent
└── dto/          form objects with validation
src/main/resources
├── templates/    Thymeleaf views
├── static/css/   styles (light and dark)
└── db/migration/ Flyway SQL
```
