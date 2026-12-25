# Roadmap — Progressive Delivery Control Plane

**Status: Building (Phase A+B; glass console live on Pages in sample mode, backend not verified live, phone tap test pending).**

## In plain English
Release slowly with evidence: 5% → 25% → 50% → 100%, pause on warning,
roll back on hard failure, every decision with a written reason.

## Phase A — Foundation fix
- [x] Backslash filenames replaced by correct `src/main/java/...` paths
      (old backslash files still need deletion on GitHub — see deploy notes;
      snapshot push cannot delete).
- [x] Tests: step validation, advance/pause/rollback thresholds, low-sample
      pause, resume rules, approval gate, viewer/operator roles, history.
- [x] API versioned to `/api/v1`.
- [ ] CI green on GitHub (workflow is on GitHub via browser paste; green run
      not claimed here).

## Phase B — Glass release console
- [x] Glass console: list/create (live validation), policy editor, approval
      gate, scenarios Healthy/Warning/Hard/Low, decision log with reasons,
      pause/resume/approve, 2-step rollback in a separated danger zone.
- [x] i18n English default + Hindi + Arabic RTL; Glass/Dark/System/Day.
- [x] Viewer vs operator; sample mode labelled; backend via `?api=`.
- [x] Deploy config: `render.yaml` + Cloudflare Pages (`frontend/`).
- [x] Cloudflare Pages live deploy — https://progressive-delivery-control-plane.pages.dev (verified 2026-12-25, sample mode default, auto-deploys on push)
- [x] Plain-English Help / how-it-works in README + console (i18n en/hi/ar)
- [ ] Render backend live deploy verified + phone tap test (Gate 2, Saurabh's browser logins).

## Phase C — Guardrails + real orchestration (local)
- [ ] Signed metrics ingestion, audit log, OIDC/JWT (replace demo X-Role).
- [ ] Guardrail evaluation window (not a single observation).
- [ ] Local kind cluster demo: two versions, traffic shift, OpenFeature flag.
      Live demo simulated + labelled. Policy checks before promotion.

## Phase D — Ship v1.0
- [ ] End-to-end demo script + GIF, seeded data, real screenshots.
- [ ] Tag v1.0, portfolio card (shipped features only), LinkedIn draft with approval.

## Standing rules
Plain English first · no language barrier (picker, English default, no locale
auto-switch) · Dark/System/Day + glass preserved · 10 UX + 7 UI rules (glass
exception) · zero spend · honest Raw/Building/Shipped/Live labels · one grouped
approval per push · loop test before "done".
