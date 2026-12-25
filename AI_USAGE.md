# AI Usage Log

Every substantial use of AI tools (more than a few lines of completion, e.g. a generated class,
tests, a pipeline or a refactoring) gets one entry, as required by the course AI guidelines.

| Date | Student | Tool / model | Purpose | Affected files / PR | Own changes after generation |
|------|---------|--------------|---------|---------------------|------------------------------|
| 2026-12-15 | C. Melchior | Claude Code, Claude Opus 5.5 | Generate initial project skeleton (backend, frontend, Docker Compose, CI, templates) | Initial commits | Reviewed and tested locally; requested changes (generic naming, npm helper scripts, dev database auto-start) |
| 2026-12-16 | C. Melchior | Claude Code, Claude Opus 5.5 | Registration and login: backend (Spring Security, JWT, user feature), Angular pages with Angular Material, tests | backend/src/**/user, backend/src/**/security, frontend/src/app/auth, frontend/src/app/account, issue #2 | Defined scope, architecture (layered, package by feature, DTOs only at API) and code/test style; reviewed the code |
| 2026-12-24 | R. del Fabro | Claude Code, Claude Opus 5.6 | Messaging feature for the web app: contact requests, private conversations, notifications, WebSocket connection, tests | backend/src/**/contact, messaging, notification, realtime, user; frontend/src/app/contacts, messaging, notifications, realtime, auth; frontend/nginx.conf | Reviewd and tested. Fixed dependency errors when running "npm run setup". Rebuild dependencies. Feature integration tested with two accounts and DB check |
