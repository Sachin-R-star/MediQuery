# MediQueue — Local Clinic Live Token & Queue Manager

Java Full Stack web application built with **Spring Boot 4 + Spring Data JPA + Hibernate + Spring Security (JWT) + OpenPDF + React (Vite)** and live **Server-Sent Events (SSE)** queue synchronization.

## Architecture
- **Frontend (`frontend/`)**: React 19 + Vite (`Patient Booking & Tracker`, `TV Waiting Board`, `Reception Desk`, `Doctor & Rx PDF`)
- **Backend (`backend/`)**: Java 17, Spring Boot WebMVC, Spring Data JPA / Hibernate, Spring Security (HMAC-SHA256 JWT), OpenPDF
- **Database**:
  - Default (`h2` profile): Zero-setup persistent H2 file DB (`./data/mediqueue`)
  - Production (`postgres` or `mysql` profile): PostgreSQL / MySQL via `.env` / `docker-compose.yml`

## Quick Start

### 1. Run Backend (Spring Boot)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Backend runs on `http://localhost:8080`.

### 2. Run Frontend (React + Vite)
```powershell
cd frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173` (proxies `/api` to `http://localhost:8080`).

### Demo Staff Credentials
- **Receptionist**: `reception` / `MediQueue@123`
- **Doctor (OPD-1)**: `dr.aarav` / `Doctor@123`
- **Doctor (OPD-2)**: `dr.priya` / `Doctor@123`
- **Doctor (OPD-3)**: `dr.rohan` / `Doctor@123`
- **Admin**: `admin` / `Admin@123`

## Deployment (Render Backend + Vercel Frontend)

### 1. Deploy Backend on Render
- Create a **PostgreSQL** database on Render (or Neon/Supabase).
- Create a **Web Service** on Render pointing to your GitHub repo:
  - **Root Directory:** `backend`
  - **Environment / Runtime:** `Docker`
- Set Environment Variables on Render:
  - `SPRING_PROFILES_ACTIVE=postgres`
  - `DB_URL=jdbc:postgresql://<host>:5432/<dbname>?sslmode=require`
  - `DB_USERNAME=<user>`
  - `DB_PASSWORD=<password>`
  - `JWT_SECRET=<32+ char random secret>`
  - `CORS_ALLOWED_ORIGINS=https://<your-app>.vercel.app,https://*.vercel.app`

### 2. Deploy Frontend on Vercel
- Import the same GitHub repo on Vercel:
  - **Root Directory:** `frontend`
  - **Framework Preset:** `Vite`
  - **Build Command:** `npm run build`
  - **Output Directory:** `dist`
- Set Environment Variable on Vercel:
  - `VITE_API_URL=https://<your-render-service>.onrender.com/api`

## Optional Environment Variables (`.env.example`)
- `SPRING_PROFILES_ACTIVE`: `h2` (default), `postgres`, or `mysql`
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: Required only when switching from H2 to PostgreSQL or MySQL
- `JWT_SECRET`: Custom 32+ character signing key for production
- `CLINIC_NAME`, `CLINIC_ADDRESS`, `CLINIC_PHONE`: Printed on UI and Prescription PDFs
- `TWILIO_ENABLED`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM_NUMBER`: Real SMS alerts (logs safely if disabled)
- `MAIL_ENABLED`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`: SMTP email alerts (logs safely if disabled)
