<div align="center">

<img src="assets/project-banner.svg" alt="Animated progressive delivery rollout" width="900" />

# Progressive Delivery Control Plane

**Advance carefully. Pause when signals wobble. Roll back on hard failures.**

Java 21 · Spring Boot · PostgreSQL · Flyway · Docker · Glass release console

**Status: Building (Phase A+B). Live demo console:**
https://progressive-delivery-control-plane.pages.dev (Cloudflare Pages,
verified 2026-12-25; clearly-labelled sample mode by default). The backend
API is **not verified live** yet; see `docs/DEPLOY.md` and
[ROADMAP.md](ROADMAP.md) for honest phase status.

</div>

## In plain English

A new software version should not go to everyone at once. Give it to 5% of
traffic, watch health, then 25%, 50%, 100%. If health wobbles, pause. If it
breaks hard, roll back to 0%. Every decision is recorded with a written reason,
so anyone can answer "why did the release move?" later.

## Help — how it works (plain English, no tech background needed)

### What is this for?

A new software version can break things. Instead of giving it to everyone at
once, this app gives it to a few people first (5%), watches health, and only
then gives it to more people — 25%, 50%, 100%. If health wobbles it pauses;
if it breaks hard it rolls back to 0%, so users stay on the old, safe
version. Every decision is recorded with a written reason.

### Who uses it?

A **release manager / operator** runs the rollout. A **viewer** can only
watch (buttons are disabled, with the reason shown). Customers never see
this screen — it is the control room. Trying the live demo is safe: sample
data runs only in your browser and changes no real traffic. Honest boundary:
this records the *desired* traffic percentage and decisions; it does not
itself control Kubernetes, a service mesh, or cloud routing.

### Use it step by step

1. Open the [live demo](https://progressive-delivery-control-plane.pages.dev),
   keep the defaults, and tap **Create + start release**. It begins at the
   first step, for example 5% of traffic.
2. Tap **Healthy**. Health looks good, so it advances exactly one step,
   for example 5% → 25%.
3. Tap **Soft warning** or **Low sample**. It pauses instead of guessing.
   Fix the problem, then tap **Resume**.
4. Tap **Hard failure**. It rolls back to 0% automatically. You can also
   roll back by hand in the separated danger zone (two taps).
5. Read the **decision log**: every advance, pause and rollback has a
   written reason. With the **approval gate** on, a human must approve each
   advance. Language (English default / हिन्दी / العربية RTL), theme
   (Glass / Dark / System / Day), gem accent (Default + Sapphire, Emerald,
   Rubellite, Topaz, Amethyst, Aquamarine, Peridot, Tourmaline, Onyx, Diamond —
   the same gem pack as VaultFind) and role are at the top.

### Example scenario

The checkout service gets a new version. At 5% everything is healthy, so it
moves to 25%. Then errors rise to 2.5% — a soft warning — so it pauses.
The team fixes the cause and resumes. Later errors jump to 6%, a hard
failure, so it rolls back to 0% and users stay on the old, safe version.
The decision log shows each of these moves with its numbers and reason.

### What happens in the background (simple words)

You set safety limits first (per release). **Samples** means how many
requests were checked — too few, and the app refuses to guess and pauses.
**Error rate** means how many requests failed. **p95** means the slow end of
response time. Healthy numbers advance exactly one step, warning numbers
pause, bad numbers roll back, and every decision is saved with its reason
so anyone can answer "why did the release move?" later.

### `/api/v1` in simple words

`/api/v1/releases` is the address developers use to talk to the backend;
**v1 means version 1**, so future changes will not break older apps that
use it. If you are not a developer, ignore it — the demo's sample mode
needs no backend.

## What works (Phase A+B)

- **Glass release console** (`frontend/index.html`, Cloudflare Pages ready, no
  build step): release list, create with live step validation, per-release
  policy thresholds, approval-gate option, rollout progress, one-tap scenarios
  (Healthy / Soft warning / Hard failure / Low sample), custom metrics form,
  decision log with plain-English reasons, pause/resume/approve, and rollback
  as a separated 2-step confirm. English default with Hindi + Arabic (RTL)
  picker (never auto-switches), Glass/Dark/System/Day themes plus an optional
   gem accent (Default unchanged, or one of 10 gems) saved on the device, viewer
  (read-only, disabled buttons explain why) vs operator roles, sample mode
  banner when the backend is absent or waking.
- **Versioned API** `/api/v1/releases`: create (steps must strictly increase
  and end at 100; policy thresholds validated), list, get, `start`, `metrics`,
  `pause`, `resume`, `approve`, `rollback`, `evaluations` (immutable history).
  Writes require header `X-Role: operator`; viewer/no role gets 403 with a fix
  hint. OpenAPI UI at `/swagger-ui.html`, health at `/actuator/health`.

**Safety in simple words:** this public demo needs no password on purpose —
the data is practice data. For real use, set a secret `API_KEY` in the
server environment; from then on, only requests carrying a matching
`X-Api-Key` header can change anything (viewing stays open), and requests
without it get `401` with a plain-English fix hint. With `API_KEY` unset
(the demo default) nothing changes. The server also allows at most 120
requests a minute per client address (`RATE_LIMIT_PER_MINUTE`, `0` disables);
over that it answers `429` with `Retry-After`. Lists are capped:
`GET /api/v1/releases` (and `.../evaluations`) return at most 100 rows,
same JSON array as before; use `?page=0&size=20` to page through.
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

Cloudflare Pages (frontend) — **live** at
https://progressive-delivery-control-plane.pages.dev, auto-deploys on push
to `main`, sample mode by default. Render free (API + Postgres) is not
verified live yet; remaining steps are in [`docs/DEPLOY.md`](docs/DEPLOY.md).
Free backend sleeps — first load can take ~30–120 s; sample mode covers that.
Full CI/CD + Docker + Kubernetes step-by-step guide (local Docker,
kind/minikube, canary + rollback, Cloudflare/Render, verify checklist):
[`docs/DEPLOYMENT-CI-CD-DOCKER-K8S.md`](docs/DEPLOYMENT-CI-CD-DOCKER-K8S.md)
— manifests in `k8s/` (canary in `k8s/canary/`), local stack in
`docker-compose.yml`, ready-to-paste CI workflow in `docs/github-actions-ci.yml`.

## License

MIT. See LICENSE.
