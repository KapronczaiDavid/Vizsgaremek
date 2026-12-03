# Security fixes

## Before running
Follow `HARDENING.md` (secrets now come from environment variables, see `env.example`).

## What changed
- JWT principal is now `AuthPrincipal(id, role)`, so admin id 1 is no longer treated as customer id 1.
- `/api/me` and `/api/me/**` are CUSTOMER-only; `GET /api/vehicles/{id}` checks ownership (404 for non-owners);
  `PUT/DELETE /api/vehicles/{id}` are CUSTOMER-only (admins use `/api/users/{id}/vehicles`).
- `GET /api/services/all` is ADMIN-only.
- `POST /api/auth/logout` revokes the current session token.
- Session check now also requires the user/admin not to be soft-deleted.
- Deleting a user soft-deletes their vehicles and anonymises email/phone so the address can be registered again.
- Changing the email resets `email_verified` and sends a new code.
- Login throttling: 5 failures / 15 min per IP+email (in-memory, single instance). Behind a proxy set
  `server.forward-headers-strategy=framework` so the real client IP is used.
- Password max 72 bytes (bcrypt limit); CORS configured via `CORS_ALLOWED_ORIGINS`.
- Unique index on non-deleted license plates; `exists_by_admin_email` parameter type fixed.

## Not changed
- Registration still returns 409 for a taken email/phone (account enumeration is a UX trade-off).
- Existing sessions stay valid after an email change; expired session rows are never purged.

## Added in the hardening pass
- Secrets back in environment variables; `ddl-auto: none`; `show-sql: false`.
- Rate limits: register 10/h, verify-email 20/15 min, resend 10/h (per IP).
- Nightly purge of tokens expired for more than 2 days (`purge_expired_tokens` procedure + `TokenCleanupJob`).
- Minimum password length raised to 8.
- `security-checks.http` for manual verification in IntelliJ.
