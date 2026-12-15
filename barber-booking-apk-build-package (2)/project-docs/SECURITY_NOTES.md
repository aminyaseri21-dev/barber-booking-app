# Security Notes — Stage 5

## Implemented in source
- JWT secret must be at least 32 characters at server startup.
- OTP is time-limited, one-time-use, and limited to five verification attempts.
- OTP hashes use HMAC-SHA256 with `OTP_PEPPER` (or the JWT secret fallback) rather than an unsalted hash.
- Production OTP requests fail closed until a real SMS provider is configured.
- API uses Helmet, global rate limiting, role checks and generic internal-error responses.
- Android release manifest disables cleartext traffic. Debug manifest enables it only for local development.
- Android bearer token is encrypted with AES-GCM using a key held by Android Keystore.

## Still required before production
- Configure per-route OTP throttling and abuse monitoring at the reverse proxy/WAF.
- Use a dedicated high-entropy `OTP_PEPPER`, distinct from `JWT_SECRET`.
- Configure SMS delivery, resend cooldown and provider-level fraud controls.
- Restrict CORS to the real admin web origin if/when one is introduced.
- Deploy behind HTTPS; never use a local HTTP URL in release builds.
- Add refresh/revocation strategy, device/session management and audit events.
- Review database backups, access controls, secrets rotation and incident response.
- Complete privacy and legal review for phone numbers and appointment data.

This document describes source-level controls, not a completed external security audit.
