# ADR-0002: Record architecture decisions

- **Status:** Accepted
- **Date:** 2026-12-15
- **Deciders:** Group B

## Context

The course requires significant architectural decisions and trade-offs to be documented, and the
documentation has to stay consistent with the implementation.

## Decision

We record significant decisions as Architecture Decision Records (ADRs) in `docs/adr/`, using the
template in `0000-template.md`. ADRs are numbered sequentially, added through pull requests like
code, and never deleted: a replaced decision is marked as *Superseded* and links to its successor.

## Consequences

- Decisions and their reasoning are versioned next to the code and are reviewed like code.
- Writing an ADR adds a small overhead to each significant decision.
