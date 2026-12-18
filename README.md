# Gym CRM — Startup Guide

## Prerequisites

- Docker with Docker Compose (`docker compose`)

## 1. Setup Environment

Create a `.env` file from the template:

```bash
cp .env.example .env
```

Adjust credentials or ports in `.env` if needed (for example, set `DB_EXTERNAL_PORT=5433` if port `5432` is already in use locally).

## 2. Build and Run

Start PostgreSQL and Gym CRM:

```bash
docker compose up --build -d
```

Check container status:

```bash
docker compose ps
```

## 3. Verify Application

**Health check:**
```bash
curl http://localhost:8080/actuator/health
```

**Application logs:**
```bash
docker compose logs -f gym-crm-app
```

**Shell inside container:**
```bash
docker exec -it gym-crm-app sh
```

**REST API check (store & retrieve data):**
```bash
# Register a trainee (returns username, password, and JWT Bearer token)
curl -X POST http://localhost:8080/api/trainees \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ada","lastName":"Smith","dateOfBirth":"1998-06-15","address":"Main Street 10"}'

# Login with username and password (returns JWT Bearer token)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"<username>","password":"<password>"}'

# Retrieve trainee profile
curl -H "Authorization: Bearer <token>" "http://localhost:8080/api/trainees?username=<username>"

# List seeded training types
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/training-types

# Logout (revokes the current JWT token)
curl -X POST -H "Authorization: Bearer <token>" http://localhost:8080/api/auth/logout
```

## 4. Stop, Restart, and Clean Up

**Restart the application container (verify DB reconnection):**
```bash
docker compose stop gym-crm-app
docker compose start gym-crm-app
```

**Stop and remove containers (keeps database data):**
```bash
docker compose down
```

**Stop and remove containers + database volume:**
```bash
docker compose down -v
```

## Standalone Image Build & Run

```bash
docker build -t gym-crm:latest .
docker run -d --name gym-crm-app -p 8080:8080 gym-crm:latest
```
