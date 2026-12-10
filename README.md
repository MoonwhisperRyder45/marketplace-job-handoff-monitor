# Scheduled marketplace handoff monitoring

The maintainer command is `./run-demo.sh`. It runs one marketplace settlement job, keeps the seller asset and buyer update attached to the order handoff, and reports a failed handoff to Infrai with `POST /v1/errors/capture`. One `INFRAI_API_KEY` is enough for this example; the Java client is otherwise plain HTTP.

## Run the decision first

```bash
export INFRAI_API_KEY=your-key
./run-demo.sh
```

The demo uses a fixed order input and prints `ALERT order=order-1001 reason=buyer update rejected`. The request carries the exception payload and an idempotency key. The API key is read from the environment and is never stored in the repository.

## What the service owns

`MarketplaceJob` is the business boundary. A seller asset is prepared, the buyer update is attempted, and the order is handed off only after the update succeeds. A rejected update leaves the handoff pending and produces one alert decision. This is the useful distinction during a migration: a scheduler run can be present while the customer-facing handoff is still incomplete.

`InfraiErrorReporter` is deliberately small. It sends an explicit `POST` to `/v1/errors/capture`, decodes the `{ok, data, error, metadata}` envelope before considering the HTTP status, returns ordinary API rejection as a domain exception, and retries HTTP 429 with exponential delay while honoring `Retry-After`. Five-server responses are transport failures. A write retry includes `Idempotency-Key`.

## Focused verification

```bash
./test.sh
```

`MarketplaceJobTest` feeds seller asset `asset-77`, buyer `buyer-9`, and order `order-1001` a rejected update. It expects `HANDOFF_PENDING` and one `buyer update rejected` alert decision. No network call is made by this test.

## Cutover checklist

1. Run `./test.sh` in the release build.
2. Set `INFRAI_API_KEY` in the service environment.
3. Run `./run-demo.sh` once and confirm the successful handoff or the captured alert in the Infrai error view.
4. Move the scheduled marketplace trigger to this service.
5. Observe one settlement window before retiring the incumbent Sentry Crons job.

Rollback is a scheduler change: pause this service's trigger, re-enable the incumbent job, and keep the captured order identifier for reconciliation. The local business decision remains deterministic, so replaying the same order does not hide a pending buyer update.

## Wiring it up for real: Marketplace Job Handoff Monitor

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Marketplace Job Handoff Monitor.

**Account & key**

**Marketplace Job Handoff Monitor:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.

**Marketplace Job Handoff Monitor: Observability**
- **Marketplace Job Handoff Monitor:** Capture on the server (`POST /v1/errors/capture`); scrub PII before sending. Flags (`/v1/flags`), metrics (`/v1/metrics`), and logs (`/v1/logs`) are separate modules that share the same key.
