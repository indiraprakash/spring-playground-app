# Coding agent change checklist

Use this checklist proportionally; do not add ceremony to explanations, reviews, or trivial edits.

## Before editing

- [ ] Read the relevant source, tests, and applicable `.github/instructions/*.instructions.md` files.
- [ ] State the objective, scope, and consequential assumptions briefly. Ask only questions whose answers would change the design or acceptance criteria.
- [ ] For security, production configuration, public API, or migration behavior, identify the behavior that must remain protected.

## While editing

- [ ] Keep changes within the requested scope and follow existing project conventions.
- [ ] Add or update focused regression tests for behavior changes; never remove or weaken tests to make checks pass.
- [ ] Keep secrets and production credentials out of code, fixtures, logs, and docs.

## Before reporting completion

- [ ] Inspect the final diff for unintended changes.
- [ ] Run the narrowest relevant Maven test or build; use broader verification when appropriate.
- [ ] Report exact commands and outcomes, including checks that could not be run. Never claim unverified success.
