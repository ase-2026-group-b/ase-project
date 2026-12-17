# ADR-0002: Mobile-Application-Decision

- **Status:** Accepted
- **Date:** 2026-12-17
- **Deciders:** Sappl Kevin

## Context

We want to determine, which technologies we are using to develop the mobile application.

## Options considered

1. Flutter/Dart – One Codebase for many platforms, fast performance / Additional language, App-Size and Engine Overhead
2. Android Studio – Experience of the team, official integration and ecosystem of android / High resource consumption at development, platform-borders

## Decision

The decision fell in favour of Android Studio, because the team has experience with the technology. This is important to accelerate the speed of development.

## Consequences

Through the decision, less training is needed. On the other hand, it has to be kept in mind, that the debugging in the provided environment with IDE + Emulator can be slow.
