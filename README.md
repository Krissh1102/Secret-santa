# Secret Santa, Sorted 

Secret Santa with exclusion rules, a private draw, and late-dropout repair that never reveals who has whom.

**Stack:** React + TypeScript + Vite + Tailwind + Framer Motion; Spring Boot 4.1 (Java 26 source level) on Lambda; Cognito; API Gateway; DynamoDB; SAM.

## What is in the box
- **Matching engine** (`backend/.../matching`): uniform random draw with an exact Hungarian-algorithm fallback, Hall-violator error messages, and minimum-change repair after a dropout.
- **Service layer** with every authorization rule and optimistic-concurrency transactions, tested against an in-memory store with DynamoDB's transaction semantics.
- **Spring Boot API**, **DynamoDB adapter**, **JWT verification**, **SAM template**, **React app** following the brief's neo-brutalist Christmas design.

## Status (read this)
| Part | State |
|---|---|
| Matching, service, authorization, dropout, concurrency | Built and tested: 21 JUnit 5 tests pass (`backend/test-core.sh`) |
| React app | Type-checks, builds, landing/auth pages checked in a browser. Signed-in pages not exercised against a live backend |
| Spring controllers, DynamoStore, security config, pom | Written, **not compiled**: Maven Central was unreachable in the build sandbox |
| DynamoDB Local integration test | Written, **not run** (same reason) |
| SAM template, Amplify config | Written, **not deployed**. No AWS account was available, so there is no live URL |
| Portfolio design match | Colors, fonts, borders, shadows taken from the brief's spec. The portfolio source was not in the attachment, so exact component styles are approximated |

First run on your machine: `cd backend && mvn verify`. Fix any Spring Boot 4 starter name or API drift that surfaces, then follow `docs/DEPLOYMENT.md`.

## Run
```
cd backend && ./test-core.sh
cd frontend && npm ci && cp ../.env.example .env.local && npm run dev
```
Docs: `docs/ARCHITECTURE.md`, `DATABASE.md`, `API.md`, `SECURITY.md`, `DEPLOYMENT.md`.
#
