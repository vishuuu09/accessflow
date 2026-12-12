# AccessFlow – Smart Campus Access & Attendance Platform

AccessFlow is a production-style Java backend system for managing campus access and tracking attendance using NFC card simulation.

## Tech Stack
- **Backend:** Java 21, Spring Boot 3.2.3
- **Security:** Spring Security 6, OAuth2 Resource Server (JWT)
- **Database:** PostgreSQL (Storage), Redis (Caching)
- **Migrations:** Flyway
- **Documentation:** SpringDoc OpenAPI 3 (Swagger UI)
- **Testing:** JUnit 5, Mockito, MockMvc, Spring Security Test
- **DevOps:** Docker Compose, GitHub Actions CI

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              AccessFlow Architecture                         │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌──────────┐     ┌──────────────┐     ┌──────────────┐     ┌──────────┐   │
│  │  Client  │────▶│  Spring Boot │────▶│  PostgreSQL  │     │  Redis   │   │
│  │ (Web/UI) │     │   Application │     │  (Primary)   │     │ (Cache)  │   │
│  └──────────┘     └──────────────┘     └──────────────┘     └──────────┘   │
│                          │                                                 │
│                          ▼                                                 │
│                 ┌──────────────┐                                          │
│                 │    Flyway    │                                          │
│                 │  (Migrations)│                                          │
│                 └──────────────┘                                          │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Layered Architecture
- **Controller Layer** - REST endpoints, request validation, HTTP responses
- **Service Layer** - Business logic, transactions, audit logging
- **Repository Layer** - JPA data access, custom queries
- **Security Layer** - OAuth2 Resource Server (JWT), role-based access control, method security

### Security Flow
1. Client sends `Authorization: Bearer <JWT>` header
2. Spring Security's `BearerTokenAuthenticationFilter` hands the token to a Nimbus `JwtDecoder`, which validates the HS512 signature and expiry
3. `UserJwtAuthenticationConverter` loads the matching active `UserDetailsImpl` from the DB (unknown or deactivated users are rejected with 401)
4. `@PreAuthorize` SpEL expressions enforce RBAC per endpoint

## Database Design

```
┌─────────────┐       ┌─────────────┐       ┌─────────────┐
│    users    │       │  nfc_cards  │       │ access_logs │
├─────────────┤       ├─────────────┤       ├─────────────┤
│ id (PK)     │◀──────│ user_id (FK)│       │ user_id (FK)│
│ email (UQ)  │       │ card_uid(UQ)│       │ card_uid    │
│ password    │       │ is_active   │       │ gate_id     │
│ full_name   │       │ issued_at   │       │ access_type │
│ role        │       │ updated_at  │       │ status      │
│ is_active   │       └─────────────┘       │ reason      │
│ created_at  │                             │ timestamp   │
│ updated_at  │                             └─────────────┘
└─────────────┘
┌─────────────┐
│ audit_logs  │
├─────────────┤
│ id (PK)     │
│ actor_id    │
│ action      │
│ entity_type │
│ entity_id   │
│ old_value   │
│ new_value   │
│ timestamp   │
└─────────────┘
```

### Key Constraints & Indexes
- `users.email` - UNIQUE
- `nfc_cards.card_uid` - UNIQUE
- `nfc_cards.user_id` - UNIQUE (one card per user)
- `access_logs` indexes on: `card_uid`, `user_id`, `gate_id`, `timestamp`, `status`
- `audit_logs` indexes on: `actor_id`, `entity_type`, `entity_id`, `action`, `timestamp`

## Setup Instructions

### Prerequisites
- JDK 21 (Eclipse Temurin recommended)
- Docker & Docker Compose
- Maven 3.9+ (wrapper provided)

### Running the Infrastructure
Start PostgreSQL and Redis using Docker Compose:
```bash
docker-compose up -d
```

### Building the Project
```bash
./mvnw clean install
```

### Running the Application
```bash
./mvnw spring-boot:run
```
Application starts at `http://localhost:8080`

### API Documentation (Swagger UI)
```
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```
Click **Authorize** button and paste `Bearer <your-jwt-token>` to test protected endpoints.

## API Endpoints

### Authentication
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| POST | `/api/auth/register` | Register new user | Public |
| POST | `/api/auth/login` | Login and get JWT | Public |

**Register Request:**
```json
POST /api/auth/register
Content-Type: application/json

{
  "email": "student@university.edu",
  "password": "SecurePass123",
  "fullName": "John Student"
}
```

**Register Response (201):**
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "email": "student@university.edu",
  "fullName": "John Student",
  "role": "STUDENT"
}
```

**Login Request:**
```json
POST /api/auth/login
Content-Type: application/json

{
  "email": "student@university.edu",
  "password": "SecurePass123"
}
```

### NFC Card Management
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| POST | `/api/cards` | Issue new NFC card | ADMIN |
| POST | `/api/cards/{cardId}/assign/{userId}` | Assign card to user | ADMIN |
| DELETE | `/api/cards/{cardId}/assign` | Unassign card from user (204 No Content) | ADMIN |
| PATCH | `/api/cards/{cardId}/deactivate` | Deactivate NFC card | ADMIN |
| GET | `/api/cards/{cardId}` | Get card by ID | ADMIN, FACULTY |
| GET | `/api/cards/uid/{cardUid}` | Get card by UID | ADMIN, FACULTY |
| GET | `/api/cards/user/{userId}` | Get card by user ID | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/cards` | List all cards | ADMIN |

**Issue Card Request:**
```json
POST /api/cards
Authorization: Bearer <admin-token>
Content-Type: application/json

{
  "cardUid": "NFC123456789",
  "userId": 1
}
```

**Issue Card Response (201):**
```json
{
  "id": 1,
  "cardUid": "NFC123456789",
  "userId": 1,
  "userEmail": "student@university.edu",
  "userFullName": "John Student",
  "isActive": true,
  "issuedAt": "2024-01-15T10:30:00"
}
```

### Health Check
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/health` | Health check endpoint (public) |

**Response (200):**
```
AccessFlow API is running
```

### Campus Access Gateway (Entry/Exit Tracking)
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| POST | `/api/access/scan` | Scan card at gate (entry/exit) | ADMIN, FACULTY |
| GET | `/api/access` | Get all access logs | ADMIN |
| GET | `/api/access/card/{cardUid}` | Get logs by card UID | ADMIN, FACULTY |
| GET | `/api/access/user/{userId}` | Get logs by user ID | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/access/gate/{gateId}` | Get logs by gate ID | ADMIN |
| GET | `/api/access/range` | Get logs by time range | ADMIN |
| GET | `/api/access/gate/{gateId}/range` | Get logs by gate + time range | ADMIN |
| GET | `/api/access/card/{cardUid}/range` | Get logs by card + time range | ADMIN, FACULTY |
| GET | `/api/access/user/{userId}/range` | Get logs by user + time range | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/access/denied/range` | Get denied logs by time range | ADMIN |

**Scan Request:**
```json
POST /api/access/scan
Authorization: Bearer <faculty-token>
Content-Type: application/json

{
  "cardUid": "NFC123456789",
  "gateId": "GATE_MAIN",
  "accessType": "ENTRY"
}
```

**Scan Response (201):**
```json
{
  "id": 1,
  "cardUid": "NFC123456789",
  "gateId": "GATE_MAIN",
  "accessType": "ENTRY",
  "status": "GRANTED",
  "reason": null,
  "userId": 1,
  "userEmail": "student@university.edu",
  "userFullName": "John Student",
  "timestamp": "2024-01-15T08:00:00"
}
```

**Scan Response - Denied (201):**
```json
{
  "id": 2,
  "cardUid": "NFC123456789",
  "gateId": "GATE_MAIN",
  "accessType": "ENTRY",
  "status": "DENIED",
  "reason": "Card is deactivated",
  "userId": 1,
  "userEmail": "student@university.edu",
  "userFullName": "John Student",
  "timestamp": "2024-01-15T08:05:00"
}
```

### Audit Logs
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| GET | `/api/audit` | Get all audit logs | ADMIN |
| GET | `/api/audit/actor/{actorUserId}` | Get audit logs by actor | ADMIN |
| GET | `/api/audit/entity-type/{entityType}` | Get audit logs by entity type | ADMIN |
| GET | `/api/audit/range` | Get audit logs by time range | ADMIN |
| GET | `/api/audit/actor/{actorUserId}/range` | Get audit logs by actor + time range | ADMIN |
| GET | `/api/audit/entity?entityType=X&entityId=Y` | Get audit logs by entity | ADMIN |

### Attendance
| Method | Endpoint | Description | Roles |
|--------|----------|-------------|-------|
| GET | `/api/attendance/daily` | Get daily attendance report | ADMIN |
| GET | `/api/attendance/summary` | Get attendance summary | ADMIN |
| GET | `/api/attendance/user/{userId}` | Get attendance for user | ADMIN, FACULTY, STUDENT (own) |
| GET | `/api/attendance/my` | Get my attendance (current user) | STUDENT, FACULTY |

**Daily Attendance Query:**
```
GET /api/attendance/daily?date=2024-01-15
Authorization: Bearer <admin-token>
```

**Response (200):**
```json
[
  {
    "userId": 1,
    "userEmail": "student@university.edu",
    "userFullName": "John Student",
    "date": "2024-01-15",
    "firstEntry": "2024-01-15T08:00:00",
    "lastExit": "2024-01-15T17:30:00",
    "totalEntries": 1,
    "totalExits": 1,
    "status": "PRESENT"
  }
]
```

**Attendance Summary Query:**
```
GET /api/attendance/summary?startDate=2024-01-01&endDate=2024-01-31
Authorization: Bearer <admin-token>
```

**Response (200):**
```json
{
  "startDate": "2024-01-01",
  "endDate": "2024-01-31",
  "totalEntries": 1250,
  "totalExits": 1180,
  "uniqueUsers": 42,
  "deniedAccess": 15
}
```

## Testing

### Run All Tests
```bash
./mvnw test
```

### Run Security Tests Only
```bash
./mvnw test -Dtest=SecurityAuthorizationTest
```

### Test Coverage
The security test suite (`SecurityAuthorizationTest`) validates:
- ✅ Unauthenticated requests → 401 Unauthorized
- ✅ Invalid/malformed JWT → 401 Unauthorized
- ✅ Public health endpoint → 200 OK
- ✅ STUDENT cannot access ADMIN endpoints → 403 Forbidden
- ✅ ADMIN can access ADMIN endpoints → 200 OK
- ✅ Users can only access their own resources (ownership)
- ✅ Attendance endpoints respect role-based access

## CI/CD Pipeline (GitHub Actions)

The `.github/workflows/ci.yml` pipeline runs on every push/PR:
1. **Build & Compile** - `./mvnw clean compile`
2. **Unit Tests** - `./mvnw test` (H2 in-memory DB)
3. **Integration Tests** - `./mvnw verify`
4. **Test Reporting** - JUnit XML → GitHub Actions summary
5. **Docker Build** - Multi-stage build, runs health check

### CI Status
![Build Status](https://github.com/vishuuu09/accessflow/actions/workflows/ci.yml/badge.svg)

## Configuration

### Environment Variables
| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/accessflow` |
| `SPRING_DATASOURCE_USERNAME` | DB username | `${DB_USERNAME}` (env) |
| `SPRING_DATASOURCE_PASSWORD` | DB password | `${DB_PASSWORD}` (env) |
| `SPRING_DATA_REDIS_HOST` | Redis host | `localhost` |
| `SPRING_DATA_REDIS_PORT` | Redis port | `6379` |
| `ACCESSFLOW_JWT_SECRET` | JWT signing key (min 256-bit) | *required in prod* |
| `ACCESSFLOW_JWT_EXPIRATION` | Token TTL in ms | `86400000` (24h) |

### Profiles
- `default` - Development (H2 for tests, PostgreSQL for prod)
- `test` - Auto-activated for `@SpringBootTest` (H2, Flyway disabled)
- `prod` - Production (PostgreSQL, Flyway enabled, structured logging)

## Running with Docker

```bash
# Build image
docker build -t accessflow-backend .

# Run with docker-compose (includes PostgreSQL + Redis)
docker-compose up -d

# Check health
curl http://localhost:8080/api/health
```

## Key Implementation Decisions

1. **Stateless JWT** - No server-side sessions, scales horizontally
2. **Validate before Parse** - `JwtUtil.validateToken()` called before `parseToken()` to prevent exceptions on invalid tokens
3. **OAuth2 Resource Server JWT** - JWT auth is enabled via `spring-boot-starter-oauth2-resource-server` with an `NimbusJwtDecoder`; authenticated requests are built by `UserJwtAuthenticationConverter`
4. **Audit Trail** - Every state change logged with actor, old/new values, timestamp
5. **Ownership SpEL** - `@userSecurity.isCurrentUser(#userId)` allows users to access own data
6. **Redis Caching** - NFC card lookups cached for 24h, evicted on updates
7. **Flyway Migrations** - Versioned, repeatable schema evolution

---

🤖 Generated with [Claude Code](https://claude.com/claude-code)