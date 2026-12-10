# ServiceSphere

ServiceSphere is a home-services marketplace built with Spring Boot, MySQL, React, and Vite. Customers can discover professionals and request bookings; providers can manage their profiles and booking requests; administrators can review provider profiles.

## Requirements

- Java 25
- Maven 3.9+
- MySQL 8+
- Node.js 22+ and npm 10+

## Backend setup

1. Create a MySQL database:

   ```sql
   CREATE DATABASE servicesphere;
   ```

2. Copy `.env.example` as a reference and set the variables in your terminal or IDE run configuration. Spring Boot reads environment variables directly; it does not automatically load a `.env` file.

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

   Generate a strong JWT secret instead of using the example value. Set both administrator variables or leave both unset. The first admin account is created at startup only when both admin credentials are configured. Public registration cannot create admin accounts.

3. Start the backend from the repository root:

   ```bash
   mvn spring-boot:run
   ```

   The API runs at `http://localhost:8080`. Default service categories are inserted on first startup. The default JPA schema mode is `update`; set `JPA_DDL_AUTO=validate` when deploying against a schema managed separately.

4. Check backend health:

   ```text
   GET http://localhost:8080/api/health
   ```

## Frontend setup

Open a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite (usually `http://localhost:5173`). Vite proxies `/api` requests to `http://localhost:8080`. To use a separately hosted backend, set `VITE_API_BASE_URL` in `frontend/.env.local`.

## Run the full stack with Docker Compose

Requirements: Docker Desktop (or Docker Engine with the Compose plugin).

1. Copy the example environment file and edit it:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

   Set a strong `DB_PASSWORD` and generate a random `SERVICESPHERE_JWT_SECRET` with at least 32 bytes. Optionally set both admin credentials to provision an administrator account.

2. Build and start MySQL, the backend, and the frontend:

   ```bash
   docker compose up --build
   ```

3. Open:
   - Frontend: `http://localhost:5173`
   - Backend health: `http://localhost:8080/api/health`

   The frontend container serves the Vite production build through Nginx and proxies `/api` requests to the backend container. MySQL data is stored in the named `servicesphere_mysql_data` volume.

Stop the stack with `docker compose down`. To also delete the local database volume and all stored data, run `docker compose down -v`.

## Main workflows

- **Customers:** register, sign in, browse categories and available professionals, create bookings, view booking history, and cancel eligible bookings.
- **Providers:** register, submit a profile, edit and resubmit profile details, wait for admin verification, toggle availability after approval, and manage booking requests.
- **Administrators:** sign in with the provisioned admin account, review pending provider profiles, and approve or reject them.

## Tests and production build

Backend:

```bash
mvn clean verify
```

Frontend:

```bash
cd frontend
npm test
npm run build
```

Backend tests use an in-memory H2 database. GitHub Actions runs Java 25 Maven verification and Node 22 frontend tests/build for pull requests targeting `develop`.

## Important configuration

| Environment variable | Purpose |
|---|---|
| `DB_URL` | MySQL JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | MySQL credentials |
| `SERVICESPHERE_JWT_SECRET` | Required JWT signing secret (at least 32 bytes) |
| `SERVICESPHERE_JWT_EXPIRATION` | JWT lifetime in milliseconds (default: 3600000) |
| `SERVICESPHERE_ADMIN_EMAIL` / `SERVICESPHERE_ADMIN_PASSWORD` | Optional first admin credentials |
| `SERVICESPHERE_ADMIN_FULL_NAME` | Optional admin display name |
| `JPA_DDL_AUTO` | Hibernate schema mode (default: `update`) |
| `VITE_API_BASE_URL` | Optional frontend API base URL |

Never commit real credentials, JWT secrets, or local `.env` files.


## Deployment and operations

For Docker Compose deployment, health checks, CI verification, and production hardening guidance, see [the deployment and operations guide](docs/deployment-operations.md). Database backup and restore procedures are documented in [docs/database-backup.md](docs/database-backup.md).
