# Deploying the backend on Northflank (free Sandbox, MySQL included)

The Sandbox plan is free and always on, with room for this backend (one service)
and one MySQL database. Northflank builds the repo's `Dockerfile` from GitHub.
It asks for a card only to verify you; the Sandbox itself is not charged.
Northflank says the free tier is for hobby/testing use, not production.

## 1. Account and project
1. Sign up at northflank.com with GitHub. Add your card when asked (verification only).
2. **Create project** → name `incredible-facts` → pick a region that offers the free
   plan (it shows which ones). Plan: **Sandbox**.
3. **Integrations → GitHub**: allow access to `senthilskindia/IncredibleFactsBackend`.

## 2. MySQL database
1. In the project: **Create new → Addon → MySQL**.
2. Name `facts-db`, latest version, the smallest (free) resources.
   Leave **TLS** off (the backend connects inside Northflank's private network).
3. Create, wait until it is **Running**.

## 3. Link the database to the backend (secret group)
1. **Create new → Secret group** → name `facts-db-link`, type **Runtime**.
2. Under **Linked addons** → choose `facts-db` → select these keys and set the alias:

   | Addon key | Alias |
   |---|---|
   | `host` | `DB_HOST` |
   | `port` | `DB_PORT` |
   | `database` | `DB_NAME` |
   | `username` | `DB_USERNAME` |
   | `password` | `DB_PASSWORD` |

3. Restrict it to the backend service later (step 4), or leave it project-wide.

## 4. Backend service
1. **Create new → Service → Combined service** (build + deploy).
2. Repository `IncredibleFactsBackend`, branch `main`.
3. Build type **Dockerfile**, path `/Dockerfile`, context `/`.
4. Resources: the smallest free plan offered.
5. **Networking**: port `8080`, protocol **HTTP**, **Publicly expose** on.
   Northflank gives an https address like `https://p01--backend--xxxx.code.run`.
6. **Health checks**: HTTP `GET /api/health` on port 8080,
   initial delay **180 s** (Spring Boot starts slowly on a small CPU), period 30 s.
7. **Environment variables** (add as *secret* variables):

   | Variable | Value |
   |---|---|
   | `JWT_SECRET` | a long random string (`openssl rand -base64 48`) |
   | `ADMIN_EMAILS` | your admin email(s), comma-separated |
   | `CORS_ALLOWED_ORIGINS` | `https://incredible-facts-admin.incrediblefacts-app.workers.dev` |
   | `APP_TIME_ZONE` | `Asia/Kolkata` |
   | `SHOW_SQL` | `false` |
   | `SPRING_MAIL_HOST` | `smtp.gmail.com` |
   | `SPRING_MAIL_PORT` | `587` |
   | `SPRING_MAIL_USERNAME` | `incrediblefacts.app@gmail.com` |
   | `SPRING_MAIL_PASSWORD` | the Gmail App Password (no spaces) |
   | `MAIL_FROM` | `incrediblefacts.app@gmail.com` |
   | `PUBLIC_URL` | the service's https address (after the first deploy) |
   | `FIREBASE_SERVICE_ACCOUNT_JSON` | the whole contents of `config/firebase-service-account.json` |
   | `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` | `5` |
   | `JAVA_TOOL_OPTIONS` | `-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k -XX:+ExitOnOutOfMemoryError` |

   `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` come from the
   secret group in step 3 — check they appear on the service's Environment page.
8. Create. The first build takes several minutes; then watch **Logs** for
   `Started IncredibleFactsApplication`. Tables are created automatically.
9. Check `https://<your-address>/api/health` in a browser.

## 5. Point the apps at it
- Admin (Cloudflare): build variable `REACT_APP_API_URL` = the https address → **Retry build**.
- App: `PRODUCTION_URL` in `src/config/api.js` = `<address>/api` → build the release.

## 6. (Optional) Copy your local data
Your local data is in the MySQL schema `sys` (mixed with MySQL's own objects),
so dump only the app's tables. On your Mac:

```bash
TABLES=$(mysql -uroot -p -N -e "SELECT table_name FROM information_schema.tables \
  WHERE table_schema='sys' AND table_type='BASE TABLE' AND table_name<>'sys_config'")
mysqldump -uroot -p --single-transaction --no-tablespaces sys $TABLES > incredible_facts.sql
```

Then install the Northflank CLI (`npm i -g @northflank/cli`, `northflank login`),
copy the **forward** command from the addon's *Local access* section, run it, and
import with the `CONNECT_COMMAND` shown on the addon's connection page:
`mysql ... < incredible_facts.sql`. Restart the backend service afterwards.

## Updating
Push to `main` → Northflank rebuilds and redeploys automatically.
