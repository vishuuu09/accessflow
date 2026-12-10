# AccessFlow – Smart Campus Access & Attendance Platform

AccessFlow is a production-style Java backend system for managing campus access and tracking attendance using NFC card simulation.

## Tech Stack
- **Backend:** Java 21, Spring Boot 3.2.3
- **Security:** Spring Security 6, JWT
- **Database:** PostgreSQL (Storage), Redis (Caching)
- **Migrations:** Flyway
- **DevOps:** Docker Compose, GitHub Actions

## Setup Instructions

### Prerequisites
- JDK 21
- Docker & Docker Compose

### Running the Infrastructure
Start the database and cache using Docker Compose:
```bash
docker-compose up -d
```

### Building the Project
Use the provided Maven Wrapper:
```bash
./mvnw clean install
```

### Running the Application
```bash
./mvnw spring-boot:run
```

## API Endpoints

### Authentication
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| POST | `/api/auth/register` | Register new user | Public |
| POST | `/api/auth/login` | Login and get JWT | Public |

### NFC Card Management
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| POST | `/api/cards` | Issue new NFC card | ADMIN |
| POST | `/api/cards/{cardId}/assign/{userId}` | Assign card to user | ADMIN |
| DELETE | `/api/cards/{cardId}/assign` | Unassign card from user | ADMIN |
| PATCH | `/api/cards/{cardId}/deactivate` | Deactivate NFC card | ADMIN |
| GET | `/api/cards/{cardId}` | Get card by ID | ADMIN, FACULTY |
| GET | `/api/cards/uid/{cardUid}` | Get card by UID | ADMIN, FACULTY |
| GET | `/api/cards/user/{userId}` | Get card by user ID | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/cards` | List all cards | ADMIN |

### Health Check
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/health` | Health check endpoint |

### Campus Access Gateway (Entry/Exit Tracking)
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| POST | `/api/access/enter` | Record campus entry | ADMIN, FACULTY |
| POST | `/api/access/exit` | Record campus exit | ADMIN, FACULTY |
| GET | `/api/access/logs` | Get all access logs (paginated) | ADMIN |
| GET | `/api/access/logs/card/{cardUid}` | Get logs by card UID | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/access/logs/user/{userId}` | Get logs by user ID | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/access/logs/gate/{gateId}` | Get logs by gate ID | ADMIN, FACULTY |
| GET | `/api/access/logs/gate/{gateId}/range` | Get logs by gate and time range | ADMIN, FACULTY |
| GET | `/api/access/logs/range` | Get logs by time range | ADMIN |
| GET | `/api/access/logs/card/{cardUid}/range` | Get logs by card UID and time range | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/access/logs/user/{userId}/range` | Get logs by user ID and time range | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/access/logs/status/{status}/range` | Get logs by status and time range | ADMIN |
| GET | `/api/access/status/{cardUid}` | Get current inside/outside status | ADMIN, FACULTY, STUDENT (own) |

### Audit Logs
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| GET | `/api/audit` | Get all audit logs (paginated) | ADMIN |
| GET | `/api/audit/user/{userId}` | Get audit logs by actor user ID | ADMIN |
| GET | `/api/audit/entity/{entityType}/{entityId}` | Get audit logs by entity | ADMIN |
| GET | `/api/audit/action/{action}` | Get audit logs by action | ADMIN |
| GET | `/api/audit/range` | Get audit logs by time range | ADMIN |

### Attendance
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| GET | `/api/attendance/report` | Get attendance report (paginated) | ADMIN, FACULTY |
| GET | `/api/attendance/summary` | Get attendance summary | ADMIN, FACULTY |
| GET | `/api/attendance/user/{userId}` | Get attendance report for specific user | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/attendance/user/{userId}/summary` | Get attendance summary for specific user | ADMIN, FACULTY, STUDENT (own) |
