# CareerLink — Enterprise Talent Acquisition & Job Application Tracking Portal (PS015)

Full-stack microservices implementation for **PS015: Enterprise Talent Acquisition & Job Application Tracking Portal**, built with **Spring Boot 3.4.5**, **Spring Cloud 2024.0.1**, **Netflix Eureka**, **Spring Cloud Gateway**, **Spring Cloud LoadBalancer**, **JWT (HS256)**, **Spring Data JPA (H2)**, **React 18 + Vite**, and **Docker Compose**.

---

## Architecture Overview

```mermaid
flowchart LR
    UI["React + Vite Frontend (:5173)"] --> GW["API Gateway (:8080)<br/>JwtFilter + lb:// Routing"]
    GW -->|lb://auth-service| AUTH["Auth Service (:8081)<br/>BCrypt + JWT + H2"]
    GW -->|lb://profile-service| PROF["Profile Service (:8082)<br/>Candidate Profiles + H2"]
    GW -->|lb://job-service| JOB["Job Service (:8083)<br/>Job Catalog + Search + H2"]
    GW -->|lb://application-service| APP["Application Service (:8084)<br/>Tracking + LoadBalanced RestTemplate"]
    APP -->|lb://job-service| JOB
    APP -->|lb://profile-service| PROF
    AUTH -.-> EUR["Eureka Discovery Server (:8761)"]
    PROF -.-> EUR
    JOB -.-> EUR
    APP -.-> EUR
    GW -.-> EUR
```

### Design & Security Insights
- **Centralized Edge Authentication**: `api-gateway` (`JwtFilter`) validates `Authorization: Bearer <JWT>` on all non-auth routes, strips any client-spoofed `X-User-Email` / `X-User-Role` headers, and injects verified claims downstream.
- **Role-Based Access Control (RBAC)**:
  - `JOB_SEEKER`: manages candidate profile & resume text, searches open jobs, gets explainable AI job recommendations & skill gap roadmaps, reports suspicious postings, applies once per job, tracks status updates.
  - `RECRUITER`: publishes/edits/closes/deletes own job postings with AI-RFDS pre-publish compliance checks, reviews AI-scored applicant profiles, updates application status (`SUBMITTED`, `UNDER_REVIEW`, `SHORTLISTED`, `REJECTED`, `HIRED`), and monitors platform fraud alerts & recruiter trust scores.
- **EA-JRS (Explainable AI-Based Intelligent Job Recommendation System)**:
  - Implemented in `application-service` (`/api/recommendations/**`), combining skill taxonomy normalization, unstructured resume skill extraction, TF-IDF semantic cosine similarity, experience alignment, role affinity, and location fit with transparent feature attribution weights and learning roadmaps for missing skills.
- **AI-RFDS (AI-Powered Recruitment Fraud Detection System)**:
  - Implemented in `job-service` (`/api/fraud/**`), scanning every job posting and recruiter behavioral profile for upfront fee scams, off-platform contact diversion (WhatsApp/Telegram/personal email), unrealistic compensation anomalies, consumer webmail domains, multi-company shell behavior, and community fraud reports.
- **Service Discovery & Client-Side Load Balancing**: All services register with Eureka (`discovery-server`), and both API Gateway (`lb://...`) and `ApplicationController` (`@LoadBalanced RestTemplate`) resolve service instances dynamically via Spring Cloud LoadBalancer.
- **Decoupled Persistence**: Each domain service (`auth-service`, `profile-service`, `job-service`, `application-service`) owns its own isolated JPA/H2 schema (`authdb`, `profiledb`, `jobdb`, `applicationdb`) with BCrypt password hashing in `auth-service`.

---

## Ports & Services

| Service | Port | Responsibility |
|---|---:|---|
| React + Vite Frontend | 5173 | Job Seeker & Recruiter portal UI (incl. EA-JRS & AI-RFDS dashboards) |
| API Gateway | 8080 | Edge routing, CORS, JWT verification & header propagation |
| Eureka Discovery Server | 8761 | Dynamic service registry (`http://localhost:8761`) |
| Auth Service | 8081 | Registration, BCrypt login, HS256 JWT issuance |
| Profile Service | 8082 | Candidate/recruiter profile CRUD, resume text & internal lookup |
| Job Service | 8083 | Job posting CRUD, ownership guards, search & AI-RFDS Fraud Engine |
| Application Service | 8084 | Application workflow, EA-JRS Recommendation & Skill Gap Engine |

---

## Demo Credentials (Seeded Automatically)
- **Demo Recruiter**: `recruiter@careerlink.io` / `Demo@123` (plus `talent@finedge.io`, `hiring@novascale.ai`, and flagged test recruiter `fast.hiring.deals@gmail.com`)
- **Demo Job Seeker**: `candidate@careerlink.io` / `Demo@123` (plus `meera.ml@careerlink.io`, `rohan.devops@careerlink.io`, `sneha.frontend@careerlink.io`)

Or register fresh `RECRUITER` / `JOB_SEEKER` accounts from the Sign-In screen.

---

## Running Locally

### Prerequisites
- JDK 17+
- Maven 3.9+
- Node.js 20+ and npm

### 1. Start Backend Services
Run `start-backend-windows.bat` or start each module in a separate terminal from `careerlink-portal`:

```bash
mvn -pl discovery-server spring-boot:run
mvn -pl auth-service spring-boot:run
mvn -pl profile-service spring-boot:run
mvn -pl job-service spring-boot:run
mvn -pl application-service spring-boot:run
mvn -pl api-gateway spring-boot:run
```

### 2. Start Frontend
```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` (Eureka Dashboard: `http://localhost:8761`).

---

## Running Tests & Builds

### Backend Unit & Integration Tests (All 6 Modules)
```bash
mvn clean test
```

### Backend Package Build
```bash
mvn clean package
```

### Frontend Production Build
```bash
cd frontend
npm run build
```

---

## Docker Compose Deployment (Full Stack)

Deploy all 6 Spring Boot microservices + Nginx-served React frontend:

```bash
docker compose up --build
```

- Portal UI: `http://localhost:5173`
- API Gateway: `http://localhost:8080`
- Eureka Dashboard: `http://localhost:8761`
