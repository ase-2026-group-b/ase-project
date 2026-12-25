# ASE Project – Group B

Professional networking and job platform (project proposal 05), developed in the course
*Advanced Software Engineering* at the University of Klagenfurt, winter term 2026/27.

## Repository structure

| Path | Content |
|------|---------|
| [`backend/`](backend) | Spring Boot REST API (Java 25, Maven, Spring Data JPA, Flyway, PostgreSQL) |
| [`frontend/`](frontend) | Angular web application, served by nginx in production |
| [`mobile/`](mobile) | Small-device application (planned) |
| [`deploy/`](deploy) | Docker Compose setup for the production environment |
| [`scripts/`](scripts) | Helper scripts used by the root `package.json` |
| [`docs/adr/`](docs/adr) | Architecture Decision Records |
| [`.github/`](.github) | CI workflows, pull request and issue templates |
| [`DEFINITION_OF_DONE.md`](DEFINITION_OF_DONE.md) | Shared Definition of Done |
| [`AI_USAGE.md`](AI_USAGE.md) | Log of substantial AI tool usage (course requirement) |

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Node.js 24 and npm
- Docker Desktop (required for the integration tests via Testcontainers and for deployment)

Maven does not need to be installed: use the Maven Wrapper (`./mvnw`) in `backend/`.

## Quick start

All helper commands are npm scripts in the root `package.json` and work on Windows, macOS and Linux.
Docker Desktop must be running.

```bash
npm run setup        # once: install helper + frontend dependencies
npm run dev          # backend (http://localhost:8080) + frontend (http://localhost:4200)
npm test             # all backend and frontend tests
npm run prod:up      # whole stack in Docker, like production (http://localhost:8080)
npm run prod:logs    # follow the container logs
npm run prod:down    # stop the Docker stack (data is kept)
```

`npm run dev` starts the development database automatically: Spring Boot's Docker Compose support
runs `backend/compose.yaml` when the backend starts. The Angular dev server proxies `/api` to the
backend (`frontend/proxy.conf.json`).

Before the first `npm run prod:up`, copy `deploy/.env.example` to `deploy/.env` and set the values,
especially `DB_PASSWORD`.

### Without the helper scripts

```bash
cd backend && ./mvnw spring-boot:run      # backend incl. dev database
cd frontend && npm start                  # frontend
cd backend && ./mvnw verify               # backend tests (need Docker)
cd frontend && npx ng test --watch=false  # frontend tests (Vitest)
cd deploy && docker compose up -d --build # production-like stack
```

PostgreSQL data of the production-like stack is kept in the named volume `postgres-data`, so it
survives container replacement.

The web fronted in dev can be accessed via http://localhost:4200/

## Docker images

After evrey merge to `main`, the CI pipeline builds the backend and frontend images and publishes
them to the GitHub Container Registry:

- `ghcr.io/ase-2026-group-b/ase-project-backend`
- `ghcr.io/ase-2026-group-b/ase-project-frontend`

Each image is tagged with the commit (`sha-<short commit hash>`) and `latest`.

```bash
cd deploy
docker compose pull && docker compose up -d                   # run the latest images
IMAGE_TAG=sha-1a2b3c4 docker compose up -d                    # run (or roll back to) a specific version
docker compose up -d --build                                  # build the images locally instead
```

## API

The REST API is documented with OpenAPI. With the backend running, open the Swagger UI at
<http://localhost:8080/swagger-ui/index.html> (also reachable through the frontend URL).

| Endpoint | Description |
|----------|-------------|
| `POST /api/auth/register` | Create an account (`email`, `password`, `firstName`, `lastName`) |
| `POST /api/auth/login` | Log in with `email` and `password`, returns an `accessToken` (JWT) |
| `GET /api/me` | Account of the logged-in user, requires `Authorization: Bearer <token>` |
| `GET /api/users?query=<name>` | Find other users by name|
| `GET /api/contacts` | Accepted contacts and open contact requests |
| `POST /api/contacts` | Send a contact request to (`userId`) |
| `POST /api/contacts/{id}/accept` | Accept a received request and creates the conversation |
| `DELETE /api/contacts/{id}` | Decline a received or withdraw a sent request |
| `GET /api/conversations` | Own conversations with last message and unread count |
| `GET /api/conversations/{id}/messages` | Message history, 50 per page (`before=<message id>` for older messages) |
| `POST /api/conversations/{id}/messages` | Send a message with (`content`) |
| `POST /api/conversations/{id}/read` | Mark a conversation as read |
| `GET /api/notifications` | Newest notifications of the logged-in user |
| `POST /api/notifications/{id}/read`, `POST /api/notifications/read-all` | Mark notifications as read |

All endpoints except register and login require the `Authorization` header.

### Real-time updates

New messages and notifications are pushed with STOMP over WebSocket
(see [ADR-0003](docs/adr/0003-realtime-messaging.md)).
Clients connect to `/api/ws`, send the header `Authorization:
Bearer <token>` in the STOMP `CONNECT` frame and subscribe to
`/user/queue/messages` and `/user/queue/notifications`.
The connection is receive-only.

### Extension points for the application feature

- `ConversationService.create(users)` opens a private conversation, between an applicant and
  all members of the recruiting team. Only these participants can read and write it.
- `NotificationService.notifyUser(applicantId, APPLICATION_STATUS_CHANGED, text, applicationId)`
  notifies the applicant privately about a status change.

## Backend architecture

The backend is a layered monolith, packaged by feature: each feature package (e.g. `user/`)
contains its controller (presentation), service (business rules), repository and entity (data
access). DTOs are used only at the API boundary; repositories work with entities. Cross-cutting
technical code lives in `security/` and `common/`.

## Workflow

- Work on feature branches, merge into `main` only through pull requests.
- Every pull request needs passing CI checks and an approval from another group member.
- Link pull requests to their issue (`Closes #<issue>`).
- A change is done when it meets the [Definition of Done](DEFINITION_OF_DONE.md).
- Record substantial AI usage in [AI_USAGE.md](AI_USAGE.md) and add the commit trailer
  `Assisted-by: <tool> (<model>)`.
