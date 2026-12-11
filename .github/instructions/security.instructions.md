---
applyTo: "**/security/**/*.java, **/security/**/*Test.java"
---

# Security change guardrails

- Treat authentication and authorization behavior as security-critical. Do not weaken, bypass, or remove a scope, audience, issuer, expiry, or route-matching check unless the user explicitly requests that behavior change.
- Keep development-only mock authentication isolated to the `dev` profile. Never use a mock decoder or permissive token behavior in production profiles.
- Deny unimplemented API methods and routes by default; do not make them accessible merely because a request is authenticated.
- Never add real credentials, tokens, private keys, or production secrets to source, tests, fixtures, logs, or documentation. Use clearly local-only test values.
- When changing security behavior, add or update focused tests for unauthenticated access, insufficient scope, permitted scope, and relevant token-validation failures. Keep tests meaningful; do not disable, delete, or weaken assertions to make a build pass.
- Inspect the final diff for accidental changes to authorization policy. Run the focused security tests and report the exact command and outcome; do not claim unrun checks passed.
