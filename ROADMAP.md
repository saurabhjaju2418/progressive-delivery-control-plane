# Roadmap - Progressive Delivery Control Plane

**Status: Building (Raw MVP -> v1.0)** - refreshed 2026-12-20, replacing the earlier ROADMAP.md in one grouped commit
with Saurabh's approval; phases kept, Phase 1 prototype scaffold added.

## In plain English
When a new version of a service is released, do not give it to everyone at once.
Give it to 5% of traffic, watch health, then 25%, 50%, 100%. If health wobbles,
pause. If it breaks hard, roll back. This project records that plan and makes
the advance / pause / rollback decision with a written reason.

## Where it is today (honest, from the local clone)
- Java 21 / Spring Boot, PostgreSQL + Flyway, Docker Compose, Actuator.
- `POST /api/releases` validates increasing traffic steps ending at 100.
- `POST /api/releases/{id}/start`, `/metrics`, `/resume`; GET release + history.
- Demo policy: under 100 samples pauses; error rate >= 5% or p95 >= 1500 ms
  rolls back; error rate >= 2% or p95 >= 1000 ms pauses; healthy advances one step.
- Boundaries (from README): it records desired traffic and decisions; it does
  NOT control Kubernetes, a service mesh, CI/CD or cloud routing. Metrics are
  caller-submitted and unauthenticated in this slice.
- Note: some Java files in the clone have literal backslashes in their filenames
  (Windows-style paths). Fix paths before the next build; do not claim CI green
  until that is verified.

## Phase 1 - Prototype scaffold (this folder)
- [x] `phase1/index.html`: working dummy demo, no backend, no network.
  Create a release (steps 5/25/50/100), start it, submit Healthy / Soft warning /
  Hard failure / Low sample observations, see advance-pause-rollback + reason log,
  resume a paused release. Same thresholds as the real API policy above.
- [ ] Saurabh tries the demo and confirms the flow feels right.
- [ ] Fix backslash filenames; verify `docker compose up --build` + tests locally.
- Acceptance: a visitor understands the decision flow in under 2 minutes from
  the demo alone; every decision shows its reason in plain English.

## Phase 2 - Core platform
- [ ] Decide Java/Spring upgrade (existing roadmap targets Java 25 LTS + Spring
  Boot 4.2 - verify those versions are real/current before committing to them).
- [ ] Release + feature-flag CRUD, audit log, RBAC (OIDC/JWT), OpenAPI contract.
- [ ] Real release console UI (rollouts, metrics, decision history) reusing the
  Phase 1 flow; full i18n string coverage; Day/System/Dark themes.
- [ ] Unit + Testcontainers integration tests; CI green.

## Phase 3 - Real canary orchestration + guardrails
- [ ] kind/minikube demo cluster; traffic shifting by steps with approval gates
  (Argo Rollouts compatible), OpenFeature flags.
- [ ] Prometheus guardrails + auto-rollback on error/latency SLOs.
- [ ] OPA/Conftest policy checks before promotion; signed/verified telemetry,
  workload identity, environment authorisation.

## Phase 4 - Ship v1.0
- [ ] End-to-end demo deploying a sample app through the control plane.
- [ ] Walkthrough GIF/video, seeded demo data, README screenshots.
- [ ] Tag v1.0; portfolio card updated with shipped features only.

## Deployment note (needs Saurabh's decision)
Existing roadmap says frontend -> Netlify, backend -> Render. Netlify credits
were exhausted on 2026-12-18 (deploys paused) and Saurabh approved a Cloudflare
link-swap instead of upgrading, zero-spend. Proposal: frontend -> Cloudflare
Pages (free), backend -> Render free tier + PostgreSQL, CORS locked to the
frontend origin, honest "first load may take ~30-60s" note. Confirm before
writing deploy config into the repo.

## Standing rules that apply to every phase
- **Plain English first** in README/docs; technical detail second.
- **No language barrier:** mother-tongue picker, English default, never auto-switch
  from device locale. Phase 1 demo ships English/Hindi/Arabic (RTL) for the shell;
  full string coverage is a Phase 2 task, tracked openly.
- **Themes:** Day (current, preserved) / System / Dark.
- **UX:** primary button in a consistent place; labels above fields; errors explain
  the fix; scroll preserved on back; progress shown in multi-step flows; selected
  state never by colour alone; destructive actions separated from save/continue;
  empty states guide the next step; disabled buttons say why; readable line lengths.
- **UI:** no decorative gradients/glows (neutral `#f4f5f8`/white, one dark accent);
  Lucide-style line icons only, no emoji icons; no cards inside cards; no looping
  animations (150-250ms ease-out on user action only).
- **Zero spend:** free tiers only; any spend needs Saurabh's explicit approval first.
- **Honest status:** Raw / Building / Shipped / Live mean exactly that. Checkboxes
  move only for merged, tested, demoable work.
- **Approval gate:** this scaffold is local only. Nothing is pushed or published
  until Saurabh approves; group everything that fits into one approval / one commit
  with an informative message.
