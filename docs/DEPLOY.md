# Deploy (zero spend) — browser steps, honest status

Status today: **not deployed live yet.** Config is ready; the steps below need
Saurabh's browser logins (Gate 2). Do not claim a live URL until verified.

## 1. CI workflow (GitHub App cannot push `.github/workflows/*`)
1. Open github.com/saurabhjaju2418/progressive-delivery-control-plane
2. Add file -> Create new file -> path `.github/workflows/ci.yml`
3. Paste the contents of `docs/github-actions-ci.yml`, commit to `main`.
4. Actions tab should run build + tests (Testcontainers Postgres works on runners).

## 2. Backend — Render free
1. render.com -> New -> Blueprint -> connect this repo (uses `render.yaml`), free plan.
2. JDBC note: Render's database `connectionString` is
   `postgres://user:pass@host/db`; the app converts it to a JDBC URL at
   startup (DeliveryApplication), so the Blueprint env vars work as-is.
   Only if the service still fails to connect, set env vars manually:
   `DATABASE_URL=jdbc:postgresql://<host>:5432/delivery`, `DATABASE_USER`,
   `DATABASE_PASSWORD` from the Render database page (Internal Database URL parts).
3. Wait for deploy, open `https://<service>.onrender.com/actuator/health`.
   Free tier sleeps: first load may take ~30-120 seconds.
4. Verify API: `curl https://<service>.onrender.com/api/v1/releases`

## 3. Frontend — Cloudflare Pages free
1. Cloudflare dashboard -> Workers & Pages -> Create -> Pages -> Connect to Git.
2. Select this repo (add it to the Cloudflare GitHub App if not listed).
3. Build command: leave empty. Build output directory: `frontend`.
4. Deploy, then open the `*.pages.dev` URL. Sample mode works immediately.
5. To connect the live backend, open `<pages-url>/?api=https://<service>.onrender.com`
   and confirm the banner changes to "Connected to backend API."
   (A future step can bake the API URL in once the Render URL is known.)

## 4. Phone check (Saurabh)
Open the pages.dev URL on the phone, tap Healthy / Soft warning / Hard failure /
Low sample, switch Viewer (buttons must disable with a reason), try Hindi and
Arabic (RTL), Dark/System/Day themes, and the 2-step rollback.
