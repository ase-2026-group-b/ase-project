# Definition of Done

> Draft – to be agreed on by the whole team. Changes to this document go through a pull request.

A backlog item is **done** when all of the following apply:

## Functionality
- [ ] All acceptance criteria of the linked issue are met.
- [ ] The feature works in both clients where the issue requires it (web and device app).

## Tests and quality
- [ ] Unit tests cover the business rules, including failure cases.
- [ ] Integration tests cover persistence and component interfaces where affected.
- [ ] Acceptance tests exist for the acceptance criteria and reference the issue.
- [ ] All CI checks pass (build, tests, static analysis / quality gate).
- [ ] Test code follows the same quality standards as production code.

## Review
- [ ] The change was merged through a pull request linked to its issue.
- [ ] At least one other group member reviewed and approved the pull request.
- [ ] All review findings are resolved, and the reviewer checked the revisions.

## Documentation
- [ ] Affected documentation (README, ADRs, API docs) is updated.
- [ ] Significant architectural decisions are recorded as an ADR.
- [ ] Substantial AI usage is recorded in `AI_USAGE.md`.

## Integration and delivery
- [ ] The change is integrated into `main` and `main` stays in a working state.
- [ ] The application can be built and deployed with the Docker Compose setup.
- [ ] Database changes are delivered as Flyway migrations.
- [ ] The issue is moved to *Done* on the project board.
