# Production security hardening

Complete and record these controls before exposing a deployment to the public internet.

## Transport and edge protection

- [ ] Terminate HTTPS at a maintained reverse proxy or managed ingress.
- [ ] Redirect HTTP traffic to HTTPS and enable HSTS after HTTPS is verified.
- [ ] Restrict inbound database traffic to the application network.
- [ ] Apply request-size limits and rate limits at the edge.

## Secrets and identity

- [ ] Store database credentials and JWT signing keys in a secret manager.
- [ ] Use a unique, randomly generated JWT secret per environment.
- [ ] Rotate credentials on a documented schedule and after suspected exposure.
- [ ] Use a dedicated database account with only the permissions the application needs.
- [ ] Keep administrator credentials out of source control and deployment logs.

## Application and data

- [ ] Confirm public registration cannot create administrator accounts.
- [ ] Verify customer and provider ownership checks on every booking/profile operation.
- [ ] Avoid logging passwords, access tokens, or unnecessary personal information.
- [ ] Define retention and deletion rules for customer and booking data.
- [ ] Review dependency and base-image vulnerabilities before each release.

## Operations

- [ ] Encrypt backups at rest and restrict access to backup storage.
- [ ] Test restoration in an isolated environment.
- [ ] Monitor authentication failures, server errors, and unusual traffic.
- [ ] Keep an incident response contact and credential-rotation procedure available.
