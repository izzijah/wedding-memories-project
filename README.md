# Wedding RSVP

A private digital wedding invitation with RSVP support.

## Project layout

- `frontend`: Angular public invitation and RSVP form.
- `backend`: Spring Boot REST API with PostgreSQL persistence.

## Local development

### Backend

Local development reads its datasource from the gitignored `.env` file at the repository root (see the Neon section below). Without that file the backend falls back to PostgreSQL at `127.0.0.1:5432/izzlabs` with username `postgres`. Flyway is configured to baseline an existing non-empty `public` schema at version `0`, then automatically applies `V1__create_rsvps.sql` to create `public.rsvps`. Tests explicitly use an isolated H2 database and do not touch PostgreSQL. Set `ADMIN_TOKEN` to a long random secret before using the admin screen.

```powershell
cd backend
mvn spring-boot:run
```

### Neon database (local development)

Local development points at the Neon PostgreSQL instance. Credentials live in a
gitignored `.env` file at the repository root:

```dotenv
SPRING_DATASOURCE_URL=jdbc:postgresql://<neon-host>:5432/neondb?sslmode=require
SPRING_DATASOURCE_USERNAME=neondb_owner
SPRING_DATASOURCE_PASSWORD=<neon-password>
ADMIN_TOKEN=<long-random-secret>
FRONTEND_ORIGIN=http://localhost:4200
```

`application.yml` imports this file automatically via
`spring.config.import`, so the backend picks up the Neon settings no matter
whether it is started from an IDE, Maven, or a terminal. The import is optional,
so production/Docker without a `.env` file still starts normally; real
environment variables always take precedence over the file.

```powershell
cd backend
mvn spring-boot:run
```

`run-local.ps1` remains available as an alternative runner that exports the same
values into the process environment before starting Maven.

On first start Flyway creates `public.rsvps` (and `flyway_schema_history`) in
Neon. `sslmode=require` is mandatory for Neon. Never commit `.env`; commit only
the variable names.

Neon suspends idle compute. If the very first start after a pause fails with
`This connection has been closed` / `Unable to obtain connection from
database`, the database was still waking up - run `.\run-local.ps1` again.

### Frontend

```powershell
cd frontend
npm install
npm start
```

The Angular dev server proxies `/api` to `http://localhost:8080`.

## Personalise the invitation

Edit `frontend/src/app/wedding-config.ts` to replace the placeholder couple names, date, venue, map links, RSVP deadline, music, and gallery images. The current sample photos are remote Unsplash images; replace them with your own photos before sharing the invitation.

## Admin

Open the public site and use the `Pengurusan RSVP` link in the footer. The dashboard requests an `ADMIN_TOKEN` configured on the backend and provides counts, a response table, and a CSV export. The admin API routes are `/api/admin/stats`, `/api/admin/rsvps`, and `/api/admin/rsvps.csv`.

`GET /api/admin/rsvps` returns every RSVP, newest first. Add `?attending=true` to list only guests who are coming, or `?attending=false` for those who declined. All admin routes require the `X-Admin-Token` header.

## Railway (backend)

Only the backend runs on Railway; the frontend is served by Cloudflare Pages.

- Root directory: `backend` so Railway builds `backend/Dockerfile`.
- Healthcheck path: `/actuator/health`.
- Do not set `PORT` - Railway injects it and the app binds to it through `${PORT:8080}`.

Set these backend variables:

- `SPRING_DATASOURCE_URL` to the Neon JDBC URL, including `?sslmode=require`.
- `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` to the Neon credentials.
- `ADMIN_TOKEN` to a long random secret.
- `FRONTEND_ORIGIN` to the Cloudflare Pages origin, for example `https://wedding-rsvp.pages.dev`.
- `SPRING_DATASOURCE_HIKARI_INITIALIZATION_FAIL_TIMEOUT=60000` so startup survives a suspended Neon compute.
- `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=5` to stay within Neon connection limits.

For the custom domain, add `api.izzlabs.xyz` under Settings -> Networking -> Custom Domain, then
create a CNAME at the DNS provider pointing to the Railway target. Start with proxy/DNS-only; once
the Railway certificate is active, Cloudflare proxy can be enabled with SSL/TLS mode Full (strict).

## Cloudflare Pages (frontend)

- Root directory: `frontend`.
- Build command: `npm run build`.
- Output directory: `dist/wedding-rsvp/browser`.

Production builds replace `src/environments/environment.ts` with
`src/environments/environment.production.ts`, so the browser calls
`https://api.izzlabs.xyz/api`. The dev server keeps using the relative `/api` path and the
Angular proxy to `http://localhost:8080`. Keep the backend `FRONTEND_ORIGIN` in sync with the
Pages domain, otherwise the browser blocks requests with a CORS error.
