# Security model

## Implemented controls

- BCrypt password hashes and minimum 12-character registration passwords
- Normalized email lookup and rejection of public `ADMIN` self-registration
- Signed, expiring JWTs with role-to-authority translation
- Downstream JWT validation in device and alert services
- Method authorization for device mutation and alert-rule creation
- Random device API keys
- Constant-time device-key and internal-token comparison
- Internal credentials in headers/request bodies rather than query strings
- Ignored `.env` and placeholder-only `.env.example`

## Known limitations

- HS256 uses one shared secret without rotation, `kid`, revocation, or refresh tokens.
- Public registration still permits `ENGINEER`; it is demo convenience, not production enrollment.
- Device API keys are stored in plaintext and cannot be rotated.
- The internal token is a shared static secret, not mTLS/workload identity.
- There is no per-device rate limit, request-size limit, replay protection, or nonce.
- Swagger endpoints and local Compose service ports are exposed.
- There is no secret manager, audit pipeline, SBOM, or container scanning policy.

## Before exposing a derivative

- Put only the gateway behind TLS and remove public mappings for internal components.
- Generate independent secrets in a secret manager.
- Prefer asymmetric JWTs or an external identity provider with rotation/revocation.
- Replace open registration with approval and least-privilege assignment.
- Hash and rotate device credentials; consider device certificates.
- Add workload identity, rate/size limits, audit logs, reviewed migrations, backups, and supply-chain scanning.
