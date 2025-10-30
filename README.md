VSAS (Virtual Scroll Access System)

Overview
- A Spring Boot app that lets guests/members/admins browse, preview, download, upload, and manage digital “scrolls”.
- Port: `http://localhost:36109/` (configured in `src/main/resources/application.properties`).
- Data: SQLite by default, H2 when running with `dev` profile. Uploaded files live under `uploads/`.

Quick Start
- Prerequisites: Java 17+ and internet (to download Gradle wrapper deps).
- Run (SQLite):
  - `./gradlew bootRun`
  - Open `http://localhost:36109/`
- Run (H2 dev profile):
  - `SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun`

Default Accounts
- Admin is bootstrapped on first run: `admin` / `admin123`
- You can also create a guest session from the landing page without credentials.

Using The App (UI)
- Landing: `http://localhost:36109/` → create guest session or go to Login/Register.
- Login: `http://localhost:36109/login.html`
- Register: `http://localhost:36109/register.html` (password rules: ≥8 chars, 1 upper, 1 lower, 1 digit; duplicate Custom ID → 409)
- Dashboard: `http://localhost:36109/dashboard.html`
  - Browse paginated list; filter by keywords; inline preview for safe types (text/images). Preview does NOT increment downloads.
  - Owner actions: rename your scrolls and edit text/code files inline (PUT `/api/scrolls/{id}/content`).
- Profile: `http://localhost:36109/profile.html`
  - Update profile fields; change password; upload avatar (JPEG/PNG ≤ 2MB).
- Admin panel (in dashboard):
  - View users, toggle user type (ADMIN/GENERAL), delete users.
  - Add users (ADMIN/GENERAL). UI posts to `/api/users/admin/create` in this repo.

API Cheat Sheet (selected)
- Auth
  - `POST /api/users/register` → create member (returns `201`) 
  - `POST /api/users/login` or `POST /api/users/authenticate` → JWT
  - `POST /api/users/guest` → guest session
- Users
  - `GET /api/users/profile` → current user info
  - `PUT /api/users/{id}` → update profile (owner or admin)
  - `POST /api/users/{id}/password` → change password (owner/admin)
  - `POST /api/users/{id}/photo` and `GET /api/users/{id}/photo` → avatar upload/display
  - `PATCH /api/users/{id}/type?userType=ADMIN|GENERAL` → admin-only toggle
  - `DELETE /api/users/{id}` → admin-only delete
  - `POST /api/users/admin/create` → admin add users (ADMIN/GENERAL)
- Scrolls
  - `POST /api/scrolls` (multipart) → upload (non-guest)
  - `GET /api/scrolls/page` and `GET /api/scrolls/searchPage?...&page=&size=` → pagination + filters
  - `GET /api/scrolls/{id}/preview` → inline preview (no download increment)
  - `GET /api/scrolls/{id}/download` → download (increments count)
  - `PUT /api/scrolls/{id}` → rename (owner)
  - `GET /api/scrolls/{id}/content` and `PUT /api/scrolls/{id}/content` → text/code inline edit (owner)
  - `DELETE /api/scrolls/{id}` → delete (owner/admin)
  - `GET /api/scrolls/admin/stats` → admin stats

Build & Test
- Build: `./gradlew clean build`
- Run unit/integration tests: `./gradlew test`
- Coverage report (JaCoCo):
  - XML: `build/reports/jacoco/test/jacocoTestReport.xml`
  - HTML: `build/reports/jacoco/test/html/index.html` (open in a browser)

Troubleshooting
- Port already in use → change `server.port` in `application.properties` or stop the other process.
- SQLite DB file → `vsas.db` in project root. Delete it to reset persistent data (dev only).
- Upload limits → avatar ≤ 2MB (JPEG/PNG); general multipart limit 50MB (see `application.properties`).
- JWT secret/expiry → override with env vars `JWT_SECRET` and `JWT_EXPIRATION`.

Notes
- Uploaded files are stored under `uploads/scrolls` and profile photos under `uploads/profile_photos`.
- All endpoints enforce role-based checks; admin-only actions require userType `ADMIN`.
