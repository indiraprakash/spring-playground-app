---
name: spec-driven-development
description: Use proportional specification and planning for substantial, ambiguous, or high-impact software changes; avoid ceremony for routine, clearly bounded tasks.
---

# Spec-Driven Development

## Purpose

Reduce rework on changes that have meaningful requirements or design choices. Use the lightest process that makes the work clear and safe; this skill is not a reason to delay a well-defined task.

## Decide how much process to use

Apply this workflow when the user asks you to implement or materially change software. Choose the level based on uncertainty, impact, and reversibility, not just the number of files.

- **Skip the workflow** for explanations, reviews, investigations, and other read-only requests. Also skip it for trivial, local changes such as a typo, formatting fix, or an obvious one-line correction.
- **Use a brief spec and plan** for a bounded feature or bug fix when requirements are mostly clear but a few assumptions or affected files should be made explicit. State reasonable, low-risk assumptions and proceed; do not ask for approval just to repeat a clear request.
- **Use the full approval gate** when requirements are materially ambiguous, multiple viable designs have significant trade-offs, or the change is broad, hard to reverse, or consequential (for example, data migrations, public API changes, or security-sensitive behavior).

If uncertain which level applies, prefer the lighter one unless a wrong assumption could cause substantial rework or harm.

## Lightweight workflow

For a bounded change:

1. Briefly state the objective, scope, and any consequential assumptions.
2. Identify the main files or components likely to change and how the result will be verified.
3. Implement and verify the change, following the user's request and repository conventions.

Keep this proportional: a sentence or two is usually enough. Do not produce a formal task breakdown for a small change.

## Full workflow

For changes that meet the full approval-gate criteria:

### 1. Clarify and specify

- Inspect the relevant code and conventions before asking questions.
- Ask only questions whose answers would change the design, scope, or acceptance criteria. Ask up to three focused questions at once.
- If an uncertainty is minor and low-risk, state a reasonable assumption instead of blocking on it.
- Draft a concise spec covering:
  - **Objective:** the problem and intended outcome.
  - **Behavior and interfaces:** relevant inputs, outputs, and user-visible or API behavior.
  - **Scope:** what is included and explicitly out of scope.
  - **Errors and edge cases:** important invalid states and failure behavior.

### 2. Plan

Break the work into independently verifiable slices only where that improves execution. For each meaningful slice, name the expected files/components and the specific check that will verify it. Include dependencies when one slice must precede another. Avoid arbitrary line-count targets or splitting a simple change into artificial tasks.

### 3. Approval gate

Present the spec and plan, then stop for approval before implementation when a consequential decision remains for the user. If the user already gave clear approval for the specific approach, do not ask them to approve it again. If they revise the scope or a new material decision emerges, clarify that decision before proceeding.

## While implementing

- Keep changes within the agreed scope. If inspection reveals that the scope or approach must materially change, explain why and get direction before proceeding.
- Follow existing project patterns; do not invent extra process, abstractions, or documentation.
- Verify the actual acceptance criteria with the smallest relevant test, build, or check. Report what was and was not verified.
- Surface failures clearly; do not claim success when checks fail or cannot run.

## Avoid these failure modes

- Treating every multi-file change as complex or requiring a formal approval round.
- Asking questions about details that can be safely inferred from the codebase or handled with a stated assumption.
- Writing a long specification that merely restates a clear request.
- Presenting a plan and then starting implementation despite an outstanding approval gate.
- Splitting work into tiny tasks with no independent value or verification.
- Expanding scope to address unrelated issues.
