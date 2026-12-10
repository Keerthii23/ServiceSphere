# Deployment troubleshooting

## Backend does not start

1. Check the backend container logs with `docker compose logs backend`.
2. Confirm `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` match the database service.
3. Confirm MySQL is healthy before investigating application-level connection errors.
4. Run `scripts/validate-environment.sh` before starting the stack.

## Authentication fails

- Confirm `SERVICESPHERE_JWT_SECRET` is configured and contains at least 32 characters.
- Ensure the same secret is used by all backend instances that validate the same tokens.
- Check that the client sends the bearer token and that the token has not expired.
- Do not paste tokens or secret values into issue reports or logs.

## Frontend cannot reach the API

- Confirm the backend health endpoint responds at `/api/health`.
- When using Compose, confirm the frontend proxy targets the backend service name, not `localhost`.
- Inspect frontend and backend container logs for proxy and network errors.

## Health checks remain unhealthy

- Inspect `docker compose ps` and the relevant container logs.
- Check startup ordering and database readiness.
- Verify the health-check command exists in the image and its timeout allows for startup.
- Avoid disabling health checks to hide an underlying startup failure.

## Collecting a useful support report

Include the release commit, deployment method, affected endpoint, UTC timestamp, container status, and redacted error message. Never include passwords, JWTs, database URLs containing credentials, or customer personal data.
