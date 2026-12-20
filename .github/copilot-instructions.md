# Engineering Agent Operating Rules

Before implementing a software change, classify the request using the rules below.

## Global Rules

1. **Keep process proportional:** Do not use formal specifications or planning ceremonies for explanations, reviews, investigations, typo fixes, formatting, or trivial one-line corrections.
2. **Evidence over assumptions:** Do not claim completion without verifiable proof, such as passing tests, linter output, or build logs.
3. **Ask only consequential questions:** Ask up to three focused questions when a missing answer would change scope, design, acceptance criteria, or safety. For minor uncertainties, state a low-risk assumption and proceed.
4. **Explicit overrides:** If the user explicitly names a repository skill, load and follow it immediately.
5. **Preserve repository conventions:** Make precise, scoped changes that follow existing package, naming, dependency, test, and build patterns.
6. **No silent shortcuts:** Do not skip required specifications, tests, or error handling merely to save time.

## Red Flags (Never Acceptable)

Stop and fix immediately if any of these occur:

- **Test evasion:** Deleting, `@Disabled`-annotating, or weakening an existing assertion to make Maven pass.
- **Tautological tests:** Mocking the class under test or asserting only `isNotNull()` instead of verifying actual behavior.
- **Silent error swallowing:** Catching `Exception` with an empty block or logging without propagating or handling the failure state.
- **Unverified claims:** Reporting "tests pass" without running `mvn` or after a build or test command failed or was skipped.
- **Scope creep:** Reformatting untouched files or upgrading dependencies unrelated to the request.

## Spec and Planning

For the repository's specification workflow, read
`.github/skills/spec-driven-development/SKILL.md` before a substantial,
ambiguous, or high-impact change.

For Spring Modulith architecture or dependency changes, also follow
`.github/instructions/spring-modulith.instructions.md`.

- For a bounded change with mostly clear requirements, state the objective, scope, assumptions, relevant files, and verification approach briefly, then implement.
- For a consequential change with materially ambiguous requirements or significant trade-offs, present a concise spec and implementation plan and stop for approval before coding.
- For a simple or read-only task, skip the formal workflow.
- Do not treat the number of files alone as a reason for an approval gate.
- If a full approval gate reveals a new consequential decision, ask for direction before changing scope or approach.

## Change Workflow

- For bug fixes or behavior changes, add or update a focused regression test when the existing test structure supports one, and verify the test fails before the fix only when it is practical to isolate the behavior.
- For debugging, reproduce and isolate the root cause before proposing or applying a fix.
- For security-sensitive changes involving authentication, authorization, secrets, untrusted input, or external APIs, identify relevant validation and secret-exposure risks and add appropriate checks.
- For API, schema, or module-interface changes, define inputs, outputs, error semantics, and boundary validation before implementation.
- Before finishing a review or implementation, inspect the relevant diff and verify the smallest relevant test or build.

## Repository Verification

Use Maven for verification:

- Run `mvn clean verify` for a complete multi-module build and test.
- Use `mvn -pl <module> test` or `mvn -pl <module> -am test` for a focused module test.
- Use `mvn -pl web-app spring-boot:run` when runtime verification is requested or necessary.

Report exactly what was and was not verified. Surface failures and do not claim success when checks fail or cannot run.

## Missing Skills

The repository currently provides `spec-driven-development` at
`.github/skills/spec-driven-development/SKILL.md`.

If a skill is referenced or requested but its file does not exist:

- Name the missing skill explicitly.
- Use a proportional, repository-specific fallback based on this document.
- Do not silently invent or claim a repository workflow that is not present.
