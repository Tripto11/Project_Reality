# Project Reality - Java Spring Boot Edition

**Where Public Money Meets Public Reality**

A public project monitoring, transparency & accountability platform for
Bangladeshi government development projects. This is the self-hostable Java
version: host it publicly and **everyone sees the same website**, while only
you (the owner/admin) can edit - your edits appear live for all visitors.

English-only UI matching the main Project Reality app's extreme cinematic
design: film boot intro, night-scene hero with glowing Bangladesh map, orbit
rings and radar scan, word-reveal headline, glass HUD stats, cursor glow,
scroll dolly-zoom reveals, 3D-tilt cards, HUD-framed live map with spring-in
detail panel and Recent Work, six-tab project pages, compare and a
data-driven assistant. Real street map + Google Maps, citizen reporting with
verification, the full authority-response process (authority replies are
delivered to the reporter with notifications and a conversation thread;
reporter confirms or reopens), risk scores with breakdowns, strict accounts
with phone OTP, and role dashboards (Citizen / Verifier / Authority /
Journalist / Admin).

> A risk score or budget-progress gap is a **verification signal, not proof of
> corruption**. A *Verified Observation* is not confirmed misconduct. The 15
> seeded projects are clearly labelled **demo data** (fictional).

---

## Run locally (your laptop)

Requirements: **Java 17+** and **Maven 3.8+**
(check with `java -version` and `mvn -version`).

```bash
cd project-reality-java
mvn spring-boot:run
```

Then open **http://localhost:8080**

The first run downloads dependencies and seeds the demo data into an H2 file
database in `./data/` (your data survives restarts).

### Demo accounts (change or delete before real launch!)

| Role      | Email                            | Password      |
|-----------|----------------------------------|---------------|
| Admin (owner) | admin@projectreality.local   | admin123      |
| Verifier  | verifier@projectreality.local    | verifier123   |
| Authority | authority@projectreality.local   | authority123  |
| Journalist| journalist@projectreality.local  | journalist123 |
| Citizen   | citizen@projectreality.local     | citizen123    |

Public pages (home, projects, map, report, track) need **no sign-in**.
Only the Admin can create/edit projects (Admin panel). Verifiers review
citizen reports. Sign-up is required before login; a wrong password never
logs in. Passwords are BCrypt-hashed.

---

## Host publicly (so everyone sees the same site)

### 1. Build the jar

```bash
mvn clean package -DskipTests
# creates target/project-reality-1.0.0.jar
```

### 2. Run it on a server / VPS

Any host that runs Java works (a small VPS, Railway, Render, Fly.io, your own
server...). Minimum:

```bash
java -jar project-reality-1.0.0.jar
```

Put it behind HTTPS with your domain (e.g. Nginx/Caddy reverse proxy +
Let's Encrypt). Set `PORT` if your host assigns one.

### 3. Use a shared MySQL database (recommended for public hosting)

With MySQL, all visitors share one database and owner edits appear live:

```bash
SPRING_PROFILES_ACTIVE=mysql \
DB_URL=jdbc:mysql://YOUR_DB_HOST:3306/projectreality \
DB_USERNAME=your_db_user \
DB_PASSWORD=your_db_password \
java -jar project-reality-1.0.0.jar
```

Without these, the app uses the built-in H2 file database (`./data/`),
which is fine for a single small server too - just back up that folder.

### 4. Optional environment variables

| Variable | Purpose |
|---|---|
| `PORT` | Port to listen on (default 8080) |
| `SPRING_PROFILES_ACTIVE=mysql` + `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Shared MySQL database |
| `GOOGLE_MAPS_API_KEY` | Google Maps Embed API key (optional; without it the keyless Google Maps embed is used - it works when publicly hosted) |
| `SMS_PROVIDER=http` + `SMS_API_URL` + `SMS_API_KEY` + `SMS_SENDER_ID` | Real SMS for phone OTP. Without these, OTP runs in honest **demo mode**: the code is shown in-app, clearly labelled |
| `SEED_ENABLED=false` | Start with an empty database (no demo projects/accounts) |
| `UPLOAD_DIR` | Folder for uploaded photos/evidence (default `./uploads`) |

### Docker (optional)

```bash
docker build -t project-reality .
docker run -p 8080:8080 -v pr-data:/app/data -v pr-uploads:/app/uploads project-reality
```

---

## Features

- **Home** - cinematic hero, national statistics, featured projects, latest
  verified updates, live figures ticker
- **Project directory** - search/filter by division, district, type, status;
  15 seeded demo projects incl. the ৳10 crore road (70% spent vs 60% work
  done, flagged *Needs Review*)
- **Project details** - budget transparency (approved/revised/released/
  expenditure/remaining), financial vs physical progress, timeline & recent
  work, photos/evidence, verified citizen feedback, Google Maps location
- **Map** - real street map (Leaflet + OpenStreetMap/CARTO) with risk-coloured
  pins; tapping a pin/district opens full details + recent work on the map;
  Google Maps embed section + "Open in Google Maps" links
- **Citizen reporting** - report form (anonymous option, photo evidence),
  tracking ID with copy button, tracking by ID, verification workflow
  (Submitted → Under Review → More Evidence Needed → Verified Observation →
  Referred → Response Received → Closed/Rejected). Reports are **not public
  before verification**
- **Risk score 0-100** with indicator breakdown (mismatch 30, delay 25,
  revision 15, verified reports 20, stale data 10) - explicitly not proof
  of corruption
- **Accounts** - sign-up before login, strict password check, profile details
  (name, email, phone, district, occupation, bio, photo), separate profile
  page, role dashboards, admin project management where financial/progress
  updates are **new records, never overwrites**, full audit log
- **Phone OTP** - 6-digit code, BCrypt-hashed storage, 5-minute expiry,
  5-attempt limit, resend cooldown; SMS behind a provider interface
  (`SmsSender`) configured by env vars, demo mode honestly labelled
- **Public view-only** - visitors read everything without sign-in; only the
  owner/admin edits

## Tech stack

Java 17, Spring Boot 3.3.5, Spring Security (BCrypt), Spring Data JPA,
Thymeleaf, H2 (default) / MySQL (profile), Leaflet maps, Maven.

## Project structure

```
src/main/java/com/projectreality/
  config/      Security, seed data, web config
  model/       JPA entities (Project, FinancialRecord, ProgressRecord,
               CitizenReport, UserAccount, PhoneOtp, AuditLog, ...)
  repository/  Spring Data repositories
  service/     Risk scoring, OTP, SMS sender, audit, current user
  web/         Controllers (public, report, auth, admin, role dashboards)
src/main/resources/
  templates/   Thymeleaf pages (cinematic dark UI)
  static/      CSS + JS (animations, map)
  application.properties / application-mysql.properties
```

## Before real public launch - checklist

1. Change/delete the demo accounts (especially admin).
2. Set `SEED_ENABLED=false` on a fresh database, or replace demo projects
   with real, sourced project data (every figure needs a source and date).
3. Use MySQL + HTTPS + your own domain.
4. Connect a real SMS provider for phone OTP.
5. Back up the database and the uploads folder.
