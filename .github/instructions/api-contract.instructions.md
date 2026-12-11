---
applyTo: "**/controller/**/*.java, **/dto/**/*.java, **/openapi/**, **/*OpenApi*.java"
---

# API contract guardrails

- Treat routes, request/response shapes, status codes, and validation rules as public API behavior. Keep changes consistent with the existing controller and DTO patterns.
- Validate untrusted request data at the API boundary. Do not remove Bean Validation constraints or `@Valid` without explicit user direction and a documented reason.
- When changing an endpoint or DTO, update OpenAPI documentation and focused tests for success, invalid input, and authorization behavior when relevant.
- Do not invent error response bodies or claim error semantics that the application does not implement. Keep the specification aligned with actual behavior.
- Run the narrowest relevant Maven tests and report the exact command and outcome.
