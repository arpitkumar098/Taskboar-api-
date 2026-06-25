# 📋 TaskBoard API

A real-time collaborative task management REST API built with **Spring Boot 3.4**, featuring JWT authentication, role-based access control, Kanban boards, and WebSocket updates.

## 🏗 Tech Stack

| Layer | Technology |
|---|---|
| **Framework** | Spring Boot 3.4 + Java 21 |
| **Database** | PostgreSQL 16 + Hibernate/JPA |
| **Migrations** | Flyway |
| **Auth** | JWT (jjwt) + BCrypt + Spring Security |
| **Real-time** | WebSocket (STOMP) |
| **Docs** | Swagger/OpenAPI 3 (springdoc) |
| **Build** | Maven + Docker |

## 📊 Architecture

```
Controller → Service → Repository → PostgreSQL
     ↓
  WebSocket (STOMP) → Real-time clients
```

**Pattern**: Controller → Service → Repository (clean separation of concerns)

## 🚀 Quick Start

### Prerequisites
- Java 21+
- PostgreSQL 16+
- Maven 3.9+

### Local Setup

```bash
# 1. Clone and enter project
cd Taskboard-api-springboot

# 2. Create database
psql -U postgres -c "CREATE USER taskboard WITH PASSWORD 'taskboard_secret';"
psql -U postgres -c "CREATE DATABASE taskboard_db OWNER taskboard;"

# 3. Run
mvn spring-boot:run

# 4. Open
# API: http://localhost:3000
# Swagger: http://localhost:3000/swagger-ui.html
```

### Docker Setup

```bash
docker-compose up -d
# API available at http://localhost:3000
```

## 📡 API Endpoints

### Auth (`/api/v1/auth`)
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/register` | ❌ | Register new user |
| POST | `/login` | ❌ | Login, get JWT tokens |
| POST | `/refresh` | ❌ | Refresh access token |
| POST | `/logout` | ❌ | Invalidate refresh token |
| GET | `/profile` | ✅ | Get user profile |

### Workspaces (`/api/v1/workspaces`)
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | ✅ | Create workspace |
| GET | `/` | ✅ | List my workspaces |
| GET | `/:id` | ✅ | Get workspace details |
| PUT | `/:id` | ✅ | Update workspace (ADMIN) |
| DELETE | `/:id` | ✅ | Delete workspace (OWNER) |
| POST | `/:id/members` | ✅ | Add member (ADMIN) |

### Boards (`/api/v1/boards`)
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | ✅ | Create board (4 default columns) |
| GET | `/:id` | ✅ | Get board with columns & cards |
| GET | `/workspace/:wsId` | ✅ | List boards in workspace |
| DELETE | `/:id` | ✅ | Delete board (ADMIN) |
| POST | `/:id/columns` | ✅ | Add column |
| PUT | `/:id/columns/reorder` | ✅ | Reorder columns |
| GET | `/:id/activity` | ✅ | Activity audit log |

### Cards (`/api/v1/cards`)
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/` | ✅ | Create card |
| GET | `/:id` | ✅ | Get card details |
| PUT | `/:id` | ✅ | Update card |
| DELETE | `/:id` | ✅ | Delete card |
| PUT | `/:id/move` | ✅ | Move/reorder card |
| POST | `/:id/assign` | ✅ | Assign user |
| POST | `/:id/comments` | ✅ | Add comment |
| POST | `/:id/checklist` | ✅ | Add checklist item |
| PATCH | `/checklist/:itemId/toggle` | ✅ | Toggle checklist |

## 🔐 Authentication

- **Access Token**: JWT, 15min expiry, sent in `Authorization: Bearer <token>`
- **Refresh Token**: UUID, 7-day expiry, one-time use with rotation
- **Password**: BCrypt with 12 salt rounds

## 🎭 Roles

| Role | Permissions |
|---|---|
| **ADMIN** | Full access — manage members, delete workspace/boards |
| **MEMBER** | Create boards, cards, comments — can't manage members |
| **VIEWER** | Read-only access |

## 🧪 Testing

```bash
# Run all tests
mvn test

# Run with coverage
mvn test -Djacoco.enabled=true
```

## ⚙ Environment Variables

| Variable | Default | Description |
|---|---|---|
| `ACCESS_TOKEN_SECRET` | (required) | JWT signing secret |
| `REFRESH_TOKEN_SECRET` | (required) | Refresh token secret |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/taskboard_db` | Database URL |
| `SPRING_DATASOURCE_USERNAME` | `taskboard` | Database user |
| `SPRING_DATASOURCE_PASSWORD` | `taskboard_secret` | Database password |

## 📁 Project Structure

```
src/main/java/com/taskboard/
├── TaskboardApplication.java    # Entry point + @EnableAsync
├── config/                      # Security, WebSocket, OpenAPI config
├── controller/                  # REST endpoints (5 controllers)
├── dto/                         # Request/Response DTOs + ApiResponse
├── entity/                      # JPA entities (14 tables)
├── enums/                       # Priority, Role enums
├── exception/                   # AppException + GlobalExceptionHandler
├── repository/                  # Spring Data JPA repositories
├── security/                    # JWT filter, UserPrincipal, JwtService
├── service/                     # Business logic (5 services)
└── websocket/                   # STOMP WebSocket handler
```

## 📄 License

MIT
