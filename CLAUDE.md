# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build commands

Single-module Gradle project (Groovy DSL). Java 21 toolchain. Version catalog at `gradle/libs.versions.toml`.

```bash
./gradlew build -x test                 # compile + bootJar
./gradlew bootRun                       # serve on :8080
./gradlew test                          # (no tests yet)
```

No infra deps — pure Spring Web, no Kafka, no encryption, no AWS. Runs against `java -jar` or `bootRun` standalone.

## Ecosystem position

This is the **mock HTTP backend** for the 4-repo playground stack. Only `downstream-router` calls these endpoints (via the three sibling client libs in `downstream-client-playground`). `main-router` (the router) never touches HTTP; `publisher-cli` never touches HTTP. So in a smoke-test cycle, bring this up after the infra and before `downstream-router`:

```
docker compose up -d                            # main-router brings up the shared infra
cd ../downstream-service && ./gradlew bootRun   # this app on :8080
cd ../downstream-router && ./gradlew bootRun    # consumer that hits these endpoints
```

## Architecture

Stand-in HTTP backend for the three downstream client libs (bio, match, social). Three POST endpoints + a control surface to deterministically force failures.

| Path | Body | Response | Notes |
|---|---|---|---|
| `POST /process` | `RequestMessage{id, destination, payload}` | `ProcessResponse{id, status}` | Bio target (called by ES low-level RestClient) |
| `POST /match` | `MatchRequest{id, query}` | `MatchResult{id, status, score}` | Called by match-client OpenAPI |
| `POST /social` | `SocialRequest{id, handle}` | `SocialResult{id, status, reach}` | Called by social-client OpenAPI |
| `POST /control/fail` | — | 200 | Flip into failing mode (all endpoints 503) |
| `POST /control/ok` | — | 200 | Recover |

Failure modes (in order of precedence inside `ProcessController#guard`):
1. `FailureToggle` (via `/control/fail`) → 503 always.
2. `app.downstream.latency-ms` → adds artificial latency.
3. `app.downstream.fail-rate` (0.0–1.0) → probabilistic 500.

## Wire types are duplicated (intentionally)

`RequestMessage` is inlined here. The match/social request and response shapes are inner records on `ProcessController` — they're owned by this service as its API contract, distinct from the OpenAPI-generated client types in `downstream-client-playground`. Schema lives where the endpoint lives.

This repo uses `package com.example.downstreamservice` (not `com.example.downstream`) to avoid clashing with `downstream-router`'s package — both could theoretically end up on the same classpath if anyone ever wanted to. Cheap separation.

## When making changes

- **Add a new downstream endpoint**: add a `@PostMapping` to `ProcessController`. Declare its request/response inner records. Reuse `guard(id)` so it participates in the failure controls.
- **Change failure semantics**: edit `FailureToggle` or `DownstreamProperties` — those drive all endpoints uniformly.
- **Adding probabilistic failure scenarios for CB testing**: `app.downstream.fail-rate=0.5` makes half the calls 500. Useful for chaos-style smoke testing the consumer's CB; but the proper IT for that is in `downstream-router/integrationTest`, which uses WireMock for deterministic control.
- **Smoke test**:
  ```
  curl -X POST -H 'Content-Type: application/json' \
       -d '{"id":"x","destination":"standard","payload":"y"}' \
       localhost:8080/process     # → {"id":"x","status":"ok"}
  curl -X POST localhost:8080/control/fail
  curl -X POST -H 'Content-Type: application/json' \
       -d '{"id":"x","destination":"standard","payload":"y"}' \
       localhost:8080/process     # → 503
  curl -X POST localhost:8080/control/ok
  ```
