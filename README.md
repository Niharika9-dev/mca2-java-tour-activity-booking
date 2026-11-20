# Project J11 - Tour and Activity Booking Platform

Full-stack tour and activity booking platform built with **Angular**, **Java 17 / Spring Boot 3.5.16**, and **Oracle Database 21c XE**.

## Team & Project Details
- **Project Code:** J11 (Tour and Activity Booking Platform)
- **Developer:** Niharika Rana (MCA 2025–2027)
- **Tech Stack:** Angular 17+, Java 17, Spring Boot 3.5.16, Spring Security (JWT), Oracle Database 21c XE, Swagger/OpenAPI

## Architecture & Folder Layout
- `frontend/` — Angular SPA (Traveler catalog & booking, Operator dashboard & slot management, Admin moderation & metrics)
- `backend/` — Spring Boot 3.5.16 REST API with JWT authentication, RBAC, optimistic locking, and Swagger/OpenAPI
- `database/` — Oracle 21c XE setup (`create_user.sql`), 9-table schema (`schema.sql`), and Indian tour seed data (`seed_data.sql`)
- `docs/` — Sprint review notes and project documentation

## Setup & Run Instructions
1. **Database:** Run `database/create_user.sql`, `database/schema.sql`, and `database/seed_data.sql` on Oracle 21c XE (`XEPDB1`).
2. **Backend:** Copy `backend/src/main/resources/application-local.properties.example` to `application-local.properties`, set `DB_PASSWORD`, and run `./mvnw spring-boot:run` (`http://localhost:8080/swagger-ui.html`).
3. **Frontend:** Run `npm install` and `npx ng serve` inside `frontend/` (`http://localhost:4200`).

## Seeded Demo Credentials
All seeded accounts use password: `password123` (Admin: `admin@j11tours.in`).
