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

Never commit production credentials or JWT secrets.

## Build and test

```bash
mvn clean verify
```

The automated test suite uses an in-memory H2 database for tests. The GitHub Actions workflow runs the Maven verification lifecycle for pull requests targeting `main` and `develop`.

## Current API areas

- `/api/auth`: registration, login, and current-user details.
- `/api/categories`: active service categories.
- `/api/providers`: verified/available providers and provider profiles.

## Development

Create feature branches from `develop`, add tests for behavior changes, and submit pull requests against `develop`.
