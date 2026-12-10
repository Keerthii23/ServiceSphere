# ServiceSphere

**ServiceSphere** is a home-services marketplace built with Spring Boot, MySQL, React, and Vite. Customers can discover professionals and request bookings; providers can manage their profiles and booking requests; administrators can review provider profiles.

## Features

- User registration and login.
- JWT-based authentication and Spring Security.
- Service category management.
- Service provider profile management.
- Booking workflows for customers and providers.
- Administrator review and approval of provider profiles.
- Data persistence using Spring Data JPA and MySQL.
- Request validation and health monitoring.
- Spring Boot Admin server support.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Backend programming |
| Spring Boot 4.1.2 | Application framework |
| Spring Web MVC | REST API development |
| Spring Data JPA / Hibernate | Database access and ORM |
| Spring Security | Application security |
| JSON Web Token (JWT) | Token-based authentication |
| Bean Validation | Input validation |
| MySQL 8+ | Relational database |
| Maven | Backend dependency and build management |
| React | Frontend user interface |
| Vite | Frontend development and build tooling |
| Node.js 22+ / npm 10+ | Frontend tooling |
| Docker Compose | Local full-stack deployment |

## Requirements

- Java Development Kit (JDK) 25
- Maven 3.9+ (or the included Maven Wrapper)
- MySQL 8+ for a local, non-Docker setup
- Node.js 22+ and npm 10+ for frontend development
- Docker Desktop or Docker Engine with the Compose plugin (optional)

## Project Structure

The main backend modules are organized by responsibility:

```text
servicesphere/
├── .mvn/
├── src/
│   ├── main/
│   │   ├── java/com/servicesphere/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── mapper/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── ServicesphereApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/com/servicesphere/
├── frontend/
├── docs/
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

- **Controller:** Handles incoming HTTP requests.
- **Service:** Contains application business logic.
- **Repository:** Provides database access using Spring Data JPA.
- **Entity:** Represents persistent application data.
- **DTO:** Transfers request and response data.
- **Mapper:** Handles object mapping.
- **Security:** Contains authentication and security-related components.
- **Config:** Contains application configuration.

## Backend Setup

### 1. Create the database

Start MySQL and create the application database:

```sql
CREATE DATABASE servicesphere;
```

### 2. Configure environment variables

Use `.env.example` as a reference and set the variables in your terminal or IDE run configuration. Spring Boot reads environment variables directly; it does not automatically load a `.env` file.

PowerShell example:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/servicesphere"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
$env:SERVICESPHERE_JWT_SECRET = "replace-with-a-random-secret-of-at-least-32-bytes"
$env:SERVICESPHERE_JWT_EXPIRATION = "3600000"

# Optional: configure the first administrator account.
$env:SERVICESPHERE_ADMIN_EMAIL = "admin@example.com"
$env:SERVICESPHERE_ADMIN_PASSWORD = "use-a-unique-password-of-at-least-12-characters"
$env:SERVICESPHERE_ADMIN_FULL_NAME = "ServiceSphere Admin"
```

Generate a strong JWT secret instead of using the example value. Set both administrator credential variables or leave both unset. The first admin account is created at startup only when both admin credentials are configured. Public registration cannot create admin accounts.

### 3. Build and run the backend

From the repository root, use the Maven Wrapper.

Windows:

```cmd
mvnw.cmd clean verify
mvnw.cmd spring-boot:run
```

Linux or macOS:

```bash
./mvnw clean verify
./mvnw spring-boot:run
```

Alternatively, if Maven is installed:

```bash
mvn clean verify
mvn spring-boot:run
```

The API runs at `http://localhost:8080`. Default service categories are inserted on first startup. The default JPA schema mode is `update`; set `JPA_DDL_AUTO=validate` when deploying against a schema managed separately.

### 4. Check backend health

```text
GET http://localhost:8080/api/health
```

## Frontend Setup

Open a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite (usually `http://localhost:5173`). Vite proxies `/api` requests to `http://localhost:8080`. To use a separately hosted backend, set `VITE_API_BASE_URL` in `frontend/.env.local`.

## Run the Full Stack with Docker Compose

Requirements: Docker Desktop (or Docker Engine with the Compose plugin).

1. Copy the example environment file and edit it:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

2. Set a strong `DB_PASSWORD` and generate a random `SERVICESPHERE_JWT_SECRET` with at least 32 bytes. Optionally set both admin credentials to provision an administrator account.

3. Build and start MySQL, the backend, and the frontend:

   ```bash
   docker compose up --build
   ```

4. Open:
   - Frontend: `http://localhost:5173`
   - Backend health: `http://localhost:8080/api/health`

The frontend container serves the Vite production build through Nginx and proxies `/api` requests to the backend container. MySQL data is stored in the named `servicesphere_mysql_data` volume.

Stop the stack with:

```bash
docker compose down
```

To also delete the local database volume and all stored data:

```bash
docker compose down -v
```

## Main Workflows

- **Customers:** Register, sign in, browse categories and available professionals, create bookings, view booking history, and cancel eligible bookings.
- **Providers:** Register, submit a profile, edit and resubmit profile details, wait for admin verification, toggle availability after approval, and manage booking requests.
- **Administrators:** Sign in with the provisioned admin account, review pending provider profiles, and approve or reject them.

## Tests and Production Build

### Backend

```bash
./mvnw clean verify
```

On Windows:

```cmd
mvnw.cmd clean verify
```

Backend tests use an in-memory H2 database.

### Frontend

```bash
cd frontend
npm test
npm run build
```

GitHub Actions runs Java 25 Maven verification and Node 22 frontend tests/build for pull requests targeting `develop`.

## Important Configuration

| Environment variable | Purpose |
|---|---|
| `DB_URL` | MySQL JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | MySQL credentials |
| `SERVICESPHERE_JWT_SECRET` | Required JWT signing secret (at least 32 bytes) |
| `SERVICESPHERE_JWT_EXPIRATION` | JWT lifetime in milliseconds (default: `3600000`) |
| `SERVICESPHERE_ADMIN_EMAIL` / `SERVICESPHERE_ADMIN_PASSWORD` | Optional first admin credentials |
| `SERVICESPHERE_ADMIN_FULL_NAME` | Optional admin display name |
| `JPA_DDL_AUTO` | Hibernate schema mode (default: `update`) |
| `VITE_API_BASE_URL` | Optional frontend API base URL |

Never commit real credentials, JWT secrets, or local `.env` files.

## Deployment and Operations

For Docker Compose deployment, health checks, CI verification, and production hardening guidance, see [the deployment and operations guide](docs/deployment-operations.md). Database backup and restore procedures are documented in [docs/database-backup.md](docs/database-backup.md).

## Project Information

- **Project Name:** ServiceSphere
- **Description:** Home Services Marketplace
- **Group ID:** `com.servicesphere`
- **Artifact ID:** `servicesphere`
- **Version:** `0.0.1-SNAPSHOT`
- **Java Version:** 25
- **Build Tool:** Maven

---

ServiceSphere is organized as a modular home-services marketplace application, with a Spring Boot backend and a React-based frontend.
