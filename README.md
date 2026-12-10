# ServiceSphere

ServiceSphere is a Spring Boot application for a home-services marketplace. It provides APIs for customer authentication, service categories, and service-provider discovery and profiles.

## Requirements

- Java 25
- Maven 3.9+
- MySQL 8+ for local development

## Configuration

Set the following environment-backed properties in your local Spring configuration:

- Database URL, username, and password for your MySQL instance.
- `servicesphere.jwt.secret`: a strong secret of at least 32 bytes.
- `servicesphere.jwt.expiration`: token lifetime in milliseconds.
- `servicesphere.admin.email` and `servicesphere.admin.password`: optional initial administrator credentials. Set both to provision the first admin account at startup; use a unique email and a password of at least 12 characters.
- `servicesphere.admin.full-name`: optional display name for the initial administrator.

Never commit production credentials or JWT secrets. The administrator account is never publicly registerable; configure its credentials through environment variables.

## Build and test

```bash
mvn clean verify
```

The automated test suite uses an in-memory H2 database for tests. The GitHub Actions workflow runs the Maven verification lifecycle for pull requests targeting `main` and `develop`.

## Current API areas

- `/api/auth`: registration, login, and current-user details.
- `/api/categories`: active service categories.
- `/api/providers`: verified/available providers, provider profiles, and provider availability controls.
- `/api/admin/providers/pending`: administrator-only pending provider review queue.
- `PATCH /api/admin/providers/{id}/verification`: administrator-only provider approval or rejection.

## Development

Create feature branches from `develop`, add tests for behavior changes, and submit pull requests against `develop`.
