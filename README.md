<div align="center">

<img src="assets/project-banner.svg" alt="Animated progressive delivery rollout" width="900" />

# Progressive Delivery Control Plane

**Advance carefully. Pause when signals wobble. Roll back on hard failures.**

Java 21 · Spring Boot · PostgreSQL · Flyway · Docker · Glass release console

**Status: Building (Phase A+B) — not live yet.** Deploy config is ready
(`render.yaml`, Cloudflare Pages `frontend/`); see `docs/DEPLOY.md`.
The console runs in clearly-labelled sample mode until a backend is connected.

</div>

## In plain English

A new software version should not go to everyone at once. Give it to 5% of
traffic, watch health, then 25%, 50%, 100%. If health wobbles, pause. If it
breaks hard, roll back to 0%. Every decision is recorded with a written reason,
so anyone can answer "why did the release move?" later.

## What works (Phase A+B)

- **Glass release console** (`frontend/index.html`, Cloudflare Pages ready, no
  build step): release list, create with live step validation, per-release
  policy thresholds, approval-gate option, rollout progress, one-tap scenarios
  (Healthy / Soft warning / Hard failure / Low sample), custom metrics form,
  decision log with plain-English reasons, pause/resume/approve, and rollback
  as a separated 2-step confirm. English default with Hindi + Arabic (RTL)
  picker (never auto-switches), Glass/Dark/System/Day themes, viewer
  (read-only, disabled buttons explain why) vs operator roles, sample mode
  banner when the backend is absent or waking.
- **Versioned API** `/api/v1/releases`: create (steps must strictly increase
  and end at 100; policy thresholds validated), list, get, `start`, `metrics`,
  `pause`, `resume`, `approve`, `rollback`, `evaluations` (immutable history).
  Writes require header `X-Role: operator`; viewer/no role gets 403 with a fix
  hint. OpenAPI UI at `/swagger-ui.html`, health at `/actuator/health`.
- **Policy** (per release, defaults shown): under 100 samples pauses; error
  rate ≥ 5% or p95 ≥ 1500 ms rolls back; error rate ≥ 2% or p95 ≥ 1000 ms
  pauses; healthy advances exactly one step. With the approval gate on, a
  healthy result pauses for a human `approve` before advancing.
- PostgreSQL + Flyway (`V1` schema, `V2` policy/approval columns), optimistic
  locking, CORS restricted to configured origins, Docker Compose for local dev.

## Run locally

```bash
docker compose up --build          # API on :8080 with Postgres
mvn verify                         # unit + API tests; Testcontainers IT when Docker exists
python3 -m http.server 5173 -d frontend   # console in sample mode
# console against the API: http://localhost:5173/?api=http://localhost:8080
```

```bash
curl -X POST http://localhost:8080/api/v1/releases -H 'Content-Type: application/json' -H 'X-Role: operator' \
  -d '{"service":"checkout","environment":"staging","artifactRef":"sha256:demo","rolloutSteps":"5,25,50,100"}'
curl -X POST http://localhost:8080/api/v1/releases/<id>/start -H 'X-Role: operator'
curl -X POST http://localhost:8080/api/v1/releases/<id>/metrics -H 'Content-Type: application/json' -H 'X-Role: operator' \
  -d '{"errorRate":0.004,"latencyP95Ms":420,"sampleCount":1500}'
```

## Boundaries (honest)

This records desired traffic percentage and decisions; it does **not** control
Kubernetes, a service mesh, CI/CD, or cloud routing. Metrics are
caller-submitted; the `X-Role` header is demo RBAC, not authentication.
Phase C adds signed telemetry, real OIDC/JWT, guardrail windows, audit log and
a local kind-cluster traffic-shift demo (live demo stays simulated, labelled).

## Deploy (zero spend)

Cloudflare Pages (frontend) + Render free (API + Postgres). Browser steps and
the CI-workflow paste step are in [`docs/DEPLOY.md`](docs/DEPLOY.md). Free
backend sleeps — first load can take ~30–120 s; sample mode covers that.

## License

MIT. See LICENSE.
