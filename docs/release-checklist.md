# Release readiness checklist

Use this checklist for every release to a shared or production environment.

## Before release

- [ ] Review the changes included in the release and confirm the target commit.
- [ ] Run `mvn clean verify` and confirm all backend tests pass.
- [ ] Run `npm test` and `npm run build` in `frontend/`.
- [ ] Review dependency and container image vulnerability reports.
- [ ] Confirm database migrations or schema changes are backward-compatible.
- [ ] Verify production secrets are supplied by the deployment environment and are not committed.
- [ ] Confirm database backup completed and the restore procedure is available.
- [ ] Record the previous known-good image/tag and database recovery point.

## Deployment

- [ ] Deploy the backend and frontend using the approved Compose or hosting workflow.
- [ ] Confirm backend and frontend health checks are healthy.
- [ ] Run `scripts/smoke-test.sh` against the deployed URLs.
- [ ] Verify login, customer booking, provider request handling, and admin review workflows.
- [ ] Review application logs for startup errors, authentication failures, and database issues.

## After release

- [ ] Confirm monitoring and alert delivery are working.
- [ ] Record release version, deployment time, and operator.
- [ ] Keep the previous known-good release available until the observation period ends.

## Rollback

- [ ] Stop rollout if health checks or critical workflows fail.
- [ ] Restore the previous known-good application image.
- [ ] Restore the database only when data integrity requires it and after preserving the current state.
- [ ] Re-run smoke tests and document the incident and recovery actions.
