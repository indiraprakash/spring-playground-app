---
applyTo: "**/src/main/resources/db/migration/**, **/src/test/**/*MigrationTest.java"
---

# Database migration guardrails

- Treat any migration that may already have been applied outside a disposable local environment as immutable. Make schema changes in a new, correctly ordered migration instead of editing an applied migration.
- Preserve compatibility with the production database unless the user explicitly approves a breaking migration and its rollout implications.
- Keep development seed data separate from schema migrations and production startup behavior.
- Update or add migration tests when changing schema behavior. Do not delete, disable, or weaken migration tests to get a green build.
- Run the focused migration test where practical. Report whether Docker/Testcontainers was required and whether the check actually ran.
