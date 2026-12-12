# AccessFlow – Smart Campus Access & Attendance Platform

A secure, backend-driven campus access management platform built with **Java 21, Spring Boot, Spring Security, PostgreSQL, and Redis**. AccessFlow enables administrators to manage NFC cards, assign cards to users, process entry and exit scans, and maintain auditable access records.

The platform simulates an NFC/RFID-based campus access system and provides REST APIs for card management, access monitoring, attendance queries, and audit tracking.

---

## Key Features

### 1. Authentication & Authorization
- JWT-based authentication.
- User registration and login.
- Role-based access control using Spring Security.
- Role-based API authorization for Admin, Faculty, and Student users.
- Protected REST endpoints.

### 2. NFC Card Management
- Register and issue NFC cards.
- Assign cards to users.
- Unassign cards from users.
- Activate/deactivate cards.
- Retrieve cards by ID, UID, or assigned user.
- Prevent duplicate card registration and invalid assignments.

### 3. Access Control & Scan Processing
- Process simulated NFC entry and exit scans.
- Validate card status and user assignment.
- Grant or deny access based on validation rules.
- Record denied attempts with reasons.
- Maintain access history by card, user, gate, and time range.

### 4. Attendance Management
- Retrieve daily attendance records.
- Generate attendance summaries for date ranges.
- Retrieve attendance records for individual users.
- Provide user-specific attendance queries.

### 5. Audit Logging
- Track important system activities.
- Record access attempts and administrative operations.
- Store timestamps using Java `Instant` for consistent UTC-based time handling.

### 6. Caching
- Redis integration for caching.
- Cache management for NFC card operations.

---

## Technology Stack

| Category | Technologies |
|---|---|
| Language | Java 21 |
| Backend Framework | Spring Boot |
| Security | Spring Security, JWT |
| ORM | Spring Data JPA, Hibernate |
| Database | PostgreSQL 16 |
| Caching | Redis 7 |
| Database Migration | Flyway |
| API Documentation | OpenAPI, Swagger UI |
| Build Tool | Maven |
| Containerization | Docker, Docker Compose |
| Testing | JUnit, Spring Boot Test |
| Version Control | Git, GitHub |

---

## Architecture

```text
                    Client / Swagger UI
                            |
                            v
                    REST API Controllers
                            |
                            v
                  Spring Security + JWT
                            |
                            v
                     Service Layer
                            |
              +-------------+-------------+
              |             |             |
              v             v             v
         PostgreSQL       Redis       Audit Logging
              |
              v
        Flyway Migrations
```

### Main Modules

| Module | Responsibility |
|---|---|
| Authentication | Registration, login, JWT authentication |
| Users | User management and role-based access |
| NFC Cards | Card issuance, assignment and deactivation |
| Access Logs | Entry/exit scan processing and history |
| Attendance | Daily attendance and summaries |
| Audit Logs | Tracking system activities |

---

## API Documentation

Once the application is running, access the interactive Swagger documentation:

```text
http://localhost:8080/swagger-ui/index.html
```

The OpenAPI documentation exposes **45 REST API endpoints** across the application's modules.

### Important API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Authenticate a user |
| GET | `/api/cards` | Retrieve all NFC cards |
| POST | `/api/cards` | Issue a new NFC card |
| GET | `/api/cards/{cardId}` | Retrieve a card |
| POST | `/api/cards/{cardId}/assign/{userId}` | Assign a card |
| DELETE | `/api/cards/{cardId}/assign` | Unassign a card |
| PATCH | `/api/cards/{cardId}/deactivate` | Deactivate a card |
| POST | `/api/access/scan` | Process an entry/exit scan |
| GET | `/api/access` | Retrieve access logs |
| GET | `/api/attendance/daily` | Retrieve daily attendance |
| GET | `/api/attendance/summary` | Generate attendance summary |
| GET | `/api/health` | Check application health |

Refer to Swagger UI for the complete endpoint list, request schemas, response formats, and authorization requirements.

---

## Access Scan Workflow

The access scan endpoint processes simulated NFC card scans.

**Endpoint:**

```http
POST /api/access/scan
```

**Sample Request:**

```json
{
  "cardUid": "ACCESSFLOW_TEST_001",
  "gateId": "MAIN_GATE",
  "accessType": "ENTRY"
}
```

**Possible outcomes:**

| Condition | Access Decision |
|---|---|
| Active card assigned to an active user | GRANTED |
| Deactivated card | DENIED |
| Unassigned card | DENIED |
| Deactivated user account | DENIED |
| Unknown card UID | Card not found |

Access attempts are persisted with timestamps and relevant decision details.

---

## Running the Project

### Prerequisites

- Java 21
- Maven 3.9+
- Docker Desktop
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/vishuuu09/accessflow.git
cd accessflow
```

### 2. Configure Environment Variables

Create a `.env` file in the project root:

```env
DB_USERNAME=devuser
DB_PASSWORD=your_database_password
ACCESSFLOW_JWT_SECRET=your_secure_jwt_secret
```

Use a sufficiently long, randomly generated JWT secret. Do not commit `.env` or expose production credentials.

### 3. Start the Application

```bash
docker compose up -d --build
```

This starts the application and its supporting services:

- Spring Boot application
- PostgreSQL database
- Redis cache

### 4. Verify the Application

Health endpoint:

```http
GET http://localhost:8080/api/health
```

Swagger documentation:

```text
http://localhost:8080/swagger-ui/index.html
```

### 5. View Container Logs

```bash
docker compose logs -f app
```

### 6. Stop the Application

```bash
docker compose down
```

---

## Database Management

AccessFlow uses PostgreSQL for persistent storage and Flyway for version-controlled database migrations.

- Database schema is maintained through migration scripts.
- Hibernate/JPA handles entity persistence.
- Flyway validates and applies database migrations during startup.

The verified development environment successfully validated all **7 database migrations**.

---

## Testing & Verification

The project includes automated tests and integration-level verification.

**Latest verified automated test results:**

| Metric | Result |
|---|---:|
| Tests executed | 100 |
| Passed | 100 |
| Failed | 0 |
| Errors | 0 |
| Skipped | 0 |

Additional verification performed:

- Docker-based application startup.
- PostgreSQL connectivity.
- Redis connectivity.
- Flyway migration validation.
- JWT authentication and role-based authorization.
- NFC card creation, assignment, unassignment, and deactivation.
- Successful access scan processing.
- Denied scan processing for deactivated and unassigned cards.
- Access log persistence and retrieval.

Run the automated test suite using:

```bash
mvn test
```

---

## Security Considerations

- JWT-based authentication.
- Role-based endpoint authorization.
- Public registration assigns the default Student role.
- Sensitive credentials are supplied through environment variables.
- Card status and user assignment are validated before granting access.
- Access attempts are recorded for auditing.

This project is a development implementation and should undergo additional security testing and production hardening before deployment in a real campus environment.

---

## Future Improvements

- Integrate physical NFC/RFID readers.
- Add real-time gate monitoring.
- Implement notifications for denied access attempts.
- Add a frontend administration dashboard.
- Introduce automated deployment pipelines.
- Expand monitoring, observability, and security testing.

---

## Repository

**GitHub:** https://github.com/vishuuu09/accessflow

**Project:** AccessFlow – Smart Campus Access & Attendance Platform

**Built with:** Java 21 · Spring Boot · Spring Security · PostgreSQL · Redis · Docker

---

*AccessFlow demonstrates backend engineering concepts including REST API development, authentication, authorization, relational database management, caching, database migrations, automated testing, and containerized deployment.*
