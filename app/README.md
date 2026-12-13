# Agentic Commerce Trust Layer: POC

A working proof of concept of Wissen's retail lead offer: a trust layer that sits between AI shopping agents and a retailer's checkout. Every agent order passes six checks:

1. **Verify the agent**: signed request checked against a registry of known agents; impersonation and replays are rejected
2. **Verify the mandate**: the customer's signed delegation (spend cap, categories, intent, expiry)
3. **Check product and price**: against the product knowledge graph (stock, price, "does this match what the customer asked for?")
4. **Score the risk**: 0–1000 from agent, customer, order, speed, delivery and graph signals
5. **Apply policy**: approve, approve with changes, step-up (customer confirms) or decline
6. **Log and learn**: every decision kept with its reasons

## Run it

Needs **Java 21+** and nothing else: no Maven, no Gradle, no libraries.

```bash
./run.sh            # http://localhost:8080  (PORT=9000 ./run.sh to change)
./test.sh           # 21 engine tests
```

## What to try in the UI

- **Live monitor**: run a scenario (legit purchase, impersonation, price manipulation, fraud ring, velocity burst…) or switch on live agent traffic. Click any order to see each check, the risk-score breakdown and the signed request. Step-up orders can be confirmed or rejected as the customer.
- **Order builder**: build any order (agent, customer, product, price, promo codes, spend cap) and optionally forge the signature.
- **Product knowledge graph**: products, attributes, verified claims with evidence, relations, and the agent-readable schema.org JSON-LD.
- **Agent registry**: the known agents and demo customers.
- **Policy**: change thresholds and rules live; the next order uses them.

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/orders` | **Agent-facing.** Evaluate a signed order, get a decision |
| POST | `/api/simulate` | `{ "scenario": "happy" }` builds and evaluates demo orders |
| POST | `/api/orders/custom` | Order-builder form → signed order → decision |
| POST | `/api/orders/{id}/confirm` | `{ "confirmed": true }` answers a step-up |
| GET | `/api/orders/{id}` | Full decision with all checks |
| GET | `/api/audit`, `/api/stats` | Decision feed and totals |
| GET/POST | `/api/policy` | Read or update the policy |
| GET | `/api/catalog`, `/api/catalog/{sku}/jsonld`, `/api/agents`, `/api/customers`, `/api/scenarios` | Reference data |

## What is simplified

This is a demo, not production code:

- **Signatures** use HMAC-SHA256 with shared demo keys. They stand in for the real agent protocols (Visa Trusted Agent Protocol, Mastercard Agent Pay, OpenAI/Stripe ACP, Google AP2, Web Bot Auth), which use public-key signatures and tokenised credentials.
- **Risk scoring** is a transparent rules-and-weights model, not a trained ML model.
- **All data is fictional and held in memory.** Restarting clears the audit log.
- No authentication on the dashboard; it binds to `127.0.0.1` only.

## Code map

```
src/main/java/com/wissen/trust/
  TrustEngine.java   the six checks, scoring, decisions, audit log
  Simulator.java     demo scenarios and live-traffic mix
  Signer.java        agent and mandate signatures
  Data.java          agent registry, customers, product knowledge graph
  Policy.java        retailer-editable rules
  Server.java        HTTP API and static file server (JDK built-in)
  Json.java          minimal JSON reader/writer
src/test/java/...    EngineTest (plain Java, no test framework)
web/                 dashboard (HTML, CSS, vanilla JS)
```
