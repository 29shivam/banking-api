# 🏦 Banking & Finance API

A production-grade REST API for core banking operations built with **Java 17**, **Spring Boot 3**, **MySQL**, and **Redis**.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Security | Spring Security + JWT |
| Database | MySQL 8 + Spring Data JPA |
| Cache | Redis + Spring Cache |
| Migration | Flyway |
| Docs | Swagger / OpenAPI 3 |
| Build | Maven |
| Container | Docker + Docker Compose |

---

## Project Structure

```
src/main/java/com/shivam/banking/
├── BankingApiApplication.java
├── config/
│   ├── ApplicationConfig.java     # Auth beans (UserDetailsService, PasswordEncoder)
│   ├── SecurityConfig.java        # Filter chain, CORS, role-based access
│   ├── RedisConfig.java           # Cache TTL configuration per entity
│   └── OpenApiConfig.java         # Swagger with JWT auth header
├── controller/
│   ├── AuthController.java        # /auth/** (register, login, refresh, logout)
│   ├── AccountController.java     # /accounts/**
│   ├── TransactionController.java # /transactions/**
│   └── UserController.java        # /users/**
├── dto/
│   ├── request/                   # Validated inbound payloads
│   └── response/                  # Outbound API responses
├── exception/
│   ├── GlobalExceptionHandler.java
│   └── *.java                     # Custom exceptions per HTTP status
├── model/                         # JPA entities + enums
├── repository/                    # Spring Data JPA + custom JPQL queries
├── security/
│   ├── JwtService.java            # Token generation and validation
│   └── JwtAuthenticationFilter.java
├── service/
│   ├── AuthService.java / impl/
│   ├── AccountService.java / impl/
│   └── TransactionService.java / impl/
└── util/
    └── AccountNumberGenerator.java
```

---

## API Endpoints

### Auth
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/auth/register` | Register new customer |
| POST | `/api/v1/auth/login` | Login, returns JWT + refresh token |
| POST | `/api/v1/auth/refresh` | Rotate refresh token |
| POST | `/api/v1/auth/logout` | Revoke all tokens |

### Accounts
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/accounts` | Open new account |
| GET | `/api/v1/accounts` | Get my accounts |
| GET | `/api/v1/accounts/{number}` | Get account details |
| DELETE | `/api/v1/accounts/{number}` | Close account |
| PATCH | `/api/v1/accounts/{number}/status` | **[ADMIN]** Update status |

### Transactions
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/transactions` | Process transaction |
| GET | `/api/v1/transactions/{ref}` | Get by reference number |
| GET | `/api/v1/transactions/account/{number}` | Paginated history |
| GET | `/api/v1/transactions/account/{number}/range` | Filter by date range |

### Users
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/users/me` | Get own profile |
| GET | `/api/v1/users` | **[ADMIN]** List all users |
| GET | `/api/v1/users/{id}` | **[ADMIN]** Get user by ID |
| PATCH | `/api/v1/users/{id}/deactivate` | **[ADMIN]** Deactivate user |

---

## Running Locally

### Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose

### Option 1 — Docker (recommended)

```bash
git clone https://github.com/29shivam/banking-api.git
cd banking-api

# Start MySQL + Redis + App
docker-compose up --build
```

### Option 2 — Local

```bash
# Start MySQL and Redis (via Docker)
docker-compose up mysql redis -d

# Run the app
./mvnw spring-boot:run
```

The API will be live at `http://localhost:8080/api/v1`

---

## Documentation

Swagger UI: `http://localhost:8080/api/v1/swagger-ui.html`

1. Register via `POST /auth/register`
2. Login via `POST /auth/login` — copy the `accessToken`
3. Click **Authorize** in Swagger → paste `Bearer <token>`
4. All authenticated endpoints are now unlocked

---

## Key Design Decisions

- **Pessimistic locking** on `AccountRepository.findByIdWithLock()` prevents race conditions during concurrent transfers
- **Refresh token rotation** — every refresh issues a new token and revokes the old one
- **Per-cache TTL** — accounts cached 5 min, users 15 min, transactions 2 min
- **Flyway migrations** — schema versioned and auditable, never `ddl-auto: create`
- **GlobalExceptionHandler** — all errors return consistent `ApiResponse<T>` shape
- **`@PreAuthorize`** on admin endpoints — role enforcement at method level, not just filter chain

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | `root` | MySQL password |
| `JWT_SECRET` | (dev default) | 256-bit Base64 secret |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |

---

## Author

**Shivam** — [github.com/29shivam](https://github.com/29shivam) · [LinkedIn](https://linkedin.com/in/29shivam)
