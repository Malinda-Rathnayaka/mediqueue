# 🏥 MediQueue — Hospital OPD Token & Live Queue Management Backend

![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x%2F4.x-brightgreen?logo=springboot)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql)
![Redis](https://img.shields.io/badge/Redis-7.2-red?logo=redis)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)
![CI/CD](https://github.com/Malinda-Rathnayaka/mediqueue/actions/workflows/ci-pipeline.yml/badge.svg)

**MediQueue** is a production-oriented, concurrency-safe RESTful backend engineered to eliminate hospital outpatient department (OPD) waiting room congestion. It combines stateless JWT Role-Based Access Control (RBAC), JPA Optimistic Locking to prevent double-booking race conditions, and a Redis Cache-Aside strategy for sub-millisecond live token tracking.

---

## 🏗️ System Architecture

```mermaid
flowchart LR
    Client["Client / Mobile App / OPD Display"] --> Security["Spring Security + JWT Filter"]
    Security --> Controllers["REST Controllers (/api/v1/**)"]
    Controllers --> Services["Transactional Service Layer"]
    Services -->|Cache-Aside Read/Write| Redis[("Redis Cache\n(Live Queue Tokens)")]
    Services -->|JPA + Optimistic Locking| MySQL[("MySQL 8.0\n(Persistent Storage)")]
```

---

## ✨ Key Engineering Features

- **Stateless JWT Authentication & RBAC:** Enforces granular endpoint authorization across `PATIENT`, `DOCTOR`, and `ADMIN` roles via Spring Security (`@PreAuthorize`) and BCrypt password hashing.
- **Concurrency-Safe Token Allocation:** Prevents race conditions during peak booking windows using `@Transactional` boundaries and JPA `@Version` optimistic locking.
- **High-Throughput Live Queue (Redis Cache-Aside):** Serves real-time "Now Serving" token queries directly from Redis memory with a 12-hour TTL, falling back to MySQL on cache misses.
- **Standardized Error Handling:** Centralized `@RestControllerAdvice` intercepts validation failures, concurrency conflicts (`409 Conflict`), and business rule violations into uniform JSON responses.
- **Interactive API Docs & CI Pipeline:** Integrated OpenAPI 3.0 / Swagger UI and automated Maven build-and-test verification via GitHub Actions.

---

## 🛠️ Tech Stack

- **Language & Framework:** Java 25, Spring Boot, Spring Security, Spring Data JPA
- **Database & Caching:** MySQL 8.0, Redis 7.2
- **Documentation & Testing:** Springdoc OpenAPI 3 (Swagger UI), JUnit 5, Mockito, H2
- **DevOps & Containerization:** Docker, Docker Compose, GitHub Actions CI/CD

---

## 🐳 Docker & Containerized Infrastructure

MediQueue is containerized to ensure consistent environments across development, testing, and production:

- **`mediqueue-mysql` (MySQL 8.0):** Persistent relational database mapped to host port `3307` with a dedicated Docker volume (`mysql_data`) to prevent data loss across container restarts.
- **`mediqueue-redis` (Redis 7.2):** In-memory key-value store mapped to port `6379` for sub-millisecond live queue token caching.
- **`Dockerfile` (Multi-Stage Build):** Compiles the Java 25 Maven artifact and packages it into a lightweight `eclipse-temurin:25-jre-alpine` production container image.

### Useful Docker Commands
```bash
# Start MySQL and Redis containers in detached mode
docker-compose up -d

# Check running container status and health
docker ps

# Build the Spring Boot production Docker image
docker build -t mediqueue-backend:1.0 .
```

---

## 🔌 Core API Endpoints

| Method | Endpoint | Access Role | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Public | Register a new `PATIENT`, `DOCTOR`, or `ADMIN` |
| `POST` | `/api/v1/auth/login` | Public | Authenticate user and receive a JWT token |
| `GET` | `/api/v1/users/me` | Authenticated | Retrieve current logged-in user profile |
| `POST` | `/api/v1/doctors` | `ADMIN` | Create a doctor profile linked to a user account |
| `GET` | `/api/v1/doctors` | Authenticated | List all doctors (supports `/search?specialization=`) |
| `POST` | `/api/v1/doctors/schedules` | `ADMIN`, `DOCTOR` | Create a consultation session schedule |
| `GET` | `/api/v1/doctors/{doctorId}/schedules` | Authenticated | View available schedules for a specific doctor |
| `POST` | `/api/v1/appointments` | `PATIENT` | Book a sequential queue token (Optimistic Locking) |
| `GET` | `/api/v1/appointments/my-appointments` | `PATIENT` | View personal booking history and active tokens |
| `PATCH` | `/api/v1/appointments/{id}/cancel` | `PATIENT` | Cancel a booked appointment |
| `PATCH` | `/api/v1/appointments/schedules/{id}/next-token` | `DOCTOR`, `ADMIN` | Advance live queue token and update Redis cache |
| `GET` | `/api/v1/appointments/schedules/{id}/live-status` | Authenticated | Fetch real-time serving token via Redis cache |

---

## 🚀 Getting Started

### Prerequisites
- Java 25+ & Maven
- Docker & Docker Compose

### 1. Start Infrastructure (MySQL & Redis)
```bash
docker-compose up -d
```

### 2. Run the Application
```bash
mvn spring-boot:run
```

### 3. Explore Interactive API Documentation (Swagger UI)
Once running, open your browser and navigate to:
- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`

---

## 🧪 Running Automated Tests
```bash
mvn clean test -Dspring.profiles.active=test
```