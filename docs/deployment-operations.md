# ServiceSphere deployment and operations guide

This guide describes the Docker Compose deployment of the React frontend, Spring Boot API, and MySQL database.

## Prerequisites

- Docker Engine with the Docker Compose plugin
- A host with network access to pull the MySQL, Maven/Java, Node, and nginx images
- A secure location for environment secrets and database backups

## Configure the environment

Copy the example environment file:

```bash
cp .env.example .env
```

Set strong, unique values in `.env` before starting the stack:

- `DB_PASSWORD`: MySQL root password used by the Compose database and backend
- `SERVICESPHERE_JWT_SECRET`: a random signing secret of at least 32 bytes
- `SERVICESPHERE_JWT_EXPIRATION`: token lifetime in milliseconds
- `SERVICESPHERE_ADMIN_EMAIL` and `SERVICESPHERE_ADMIN_PASSWORD`: optional initial administrator account values
- `SERVICESPHERE_ADMIN_FULL_NAME`: optional administrator display name
- `JPA_DDL_AUTO`: schema mode; use a controlled migration strategy for production rather than relying on automatic schema updates

Never commit `.env`, real passwords, signing secrets, or database dumps.

## Build and start

```bash
docker compose config
docker compose build
docker compose up -d
docker compose ps
```

The database health check gates backend startup. The frontend waits for the backend health check. Check logs when a service is unhealthy:

```bash
docker compose logs --tail=200 db backend frontend
```

## Verify the deployment

The backend health endpoint is:

```text
GET http://localhost:8080/api/health
```

The browser-facing frontend is available at:

```text
http://localhost:5173
```

The frontend nginx proxy forwards API requests to the backend. If an administrator account was configured, sign in through the UI and verify provider review and category-management access.

## Backup and restore

Use the scripts documented in [Database backup and restore](database-backup.md):

```bash
bash scripts/backup-database.sh
bash scripts/restore-database.sh ./backups/<backup-file>.sql.gz
```

A restore replaces or conflicts with existing application data. Always make a fresh backup first, confirm the target environment, and test restores outside production.

## CI checks

Pull requests and pushes to `main` and `develop` run:

1. Maven backend tests and JaCoCo report generation on Java 25
2. Frontend tests and production build on Node 22
3. Docker Compose validation, image builds, stack startup, health checks, admin login, and frontend proxy smoke tests

Do not treat a successful image build alone as proof that the deployed stack is healthy; review the full-stack smoke test and container health status.

## Production hardening checklist

- [ ] Use a dedicated least-privilege database account instead of MySQL root for the application.
- [ ] Set `JPA_DDL_AUTO` to a migration-controlled mode after introducing a migration tool and reviewed schema migrations.
- [ ] Terminate HTTPS at a trusted reverse proxy and restrict direct database/backend exposure.
- [ ] Store secrets in the deployment platform's secret manager.
- [ ] Configure database backup retention, off-host copies, and periodic restore drills.
- [ ] Monitor container health, application logs, disk capacity, and database availability.
- [ ] Configure alerting and recovery objectives appropriate to the service.
- [ ] Review dependency updates and security advisories before production releases.
