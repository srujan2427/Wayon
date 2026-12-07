# WAYON Public Deployment Guide

WAYON consists of three deployable components:
1. **MySQL 8.0 Database** (Managed Cloud MySQL)
2. **Spring Boot Backend** (Java 21 Docker Web Service)
3. **Static Frontend** (HTML/CSS/JS Static Hosting with HTTPS)

## Recommended Free / Student-Friendly Architecture (2026)

| Component | Recommended Host | Notes & Limits |
| :--- | :--- | :--- |
| **MySQL 8.0** | **Aiven for MySQL** (Free Tier) or **TiDB Cloud Serverless** (MySQL-compatible) or **Railway** | Always verify current free-tier storage & connection limits before provisioning. Ensure SSL parameters match (`useSSL=true&sslMode=REQUIRED` for Aiven/TiDB). |
| **Spring Boot Backend** | **Render** (Docker Web Service, Free Tier) or **Railway** / **Koyeb** | Render Free Web Services sleep after ~15 minutes of inactivity (first request takes ~30–50s to wake up). Configure `/api/health` as the health check path. |
| **Frontend** | **Cloudflare Pages**, **Vercel**, **Netlify**, or **Render Static Site** | Free HTTPS, global CDN, zero sleep delay. |

## Step 1: Provision Managed MySQL 8.0
1. Create a MySQL 8.0 database (e.g., `wayon_db` or `defaultdb` on Aiven).
2. Copy the JDBC host, port, database name, username, and password.
3. Flyway (`src/main/resources/db/migration/V1__init_schema.sql` & `V2__seed_demo_data.sql`) runs **automatically** on Spring Boot startup and creates all 13 tables + seeded Bengaluru locations, 7 vehicle categories, 21 demo drivers/vehicles, and promo codes without overwriting user records.

## Step 2: Deploy Spring Boot Backend (Render / Railway)
Set these environment variables on your backend service (never commit them to Git):
- `SPRING_DATASOURCE_URL`: `jdbc:mysql://<HOST>:<PORT>/<DB>?useSSL=true&requireSSL=true&serverTimezone=Asia/Kolkata`
- `SPRING_DATASOURCE_USERNAME`: `<DB_USER>`
- `SPRING_DATASOURCE_PASSWORD`: `<DB_PASSWORD>`
- `JWT_SECRET`: A strong random 64-character secret
- `CORS_ALLOWED_ORIGINS`: `https://<your-frontend-domain>`

Verify `https://<your-backend-domain>/api/health` returns `{"status":"UP","database":"CONNECTED"}`.

## Step 3: Deploy Frontend
1. Update `PROD_API_URL` in `frontend/js/config.js` to `https://<your-backend-domain>/api`.
2. Push to GitHub and connect `frontend/` to Cloudflare Pages / Vercel / Netlify / Render Static Site.
3. Test from a fresh incognito browser window:
   - Open the public URL -> Register -> Log In -> Book a Ride -> Simulate Payment -> Track & Complete -> View My Rides -> Cancel another ride -> Log Out.
