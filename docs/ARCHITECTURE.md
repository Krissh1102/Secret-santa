# Architecture

```
Browser (React, Amplify Hosting)
   | Cognito SRP sign-in -> ID token (JWT)
   v
API Gateway (REST, Cognito authorizer, throttling)
   v
Lambda (Spring Boot behind the Lambda Web Adapter)
   |-- Spring Security re-verifies the JWT (signature, issuer, audience, token_use)
   |-- ApiController -> SecretSantaService (all rules and authorization)
   |-- Matcher (pure Java, no framework)
   v
DynamoDB (single table, TransactWriteItems with conditions)
```

## Layering and portability
`matching/`, `service/`, `repository/Store.java` and `exception/` have no Spring or AWS imports. They compile and test with a bare JDK
(`backend/test-core.sh`). Spring and the DynamoDB adapter are thin shells, so the runtime (managed java25 or a Java 26 container) is a packaging choice.

## Java 26 and Lambda
- Spring Boot 4.1.x documents support for Java 17 to 27.
- Lambda managed Java runtimes are `java25`, `java21`, `java17` (and older). There is no `java26`.
- Option A (simple): `mvn -Pjava25 package`, deploy as zip on `java25` with the Web Adapter layer.
- Option B (Java 26): build `backend/Dockerfile`, push to ECR, deploy with `DeployMode=image-java26`.

## Matching
Graph: givers on the left, recipients on the right, an edge unless giver = recipient or the directed pair is excluded.
- **Fresh draw:** sample uniformly random permutations and accept the first valid one (exactly uniform over valid draws). Up to 200 tries.
  If none works, fall back to the exact solver below, so tight constraints are never left to luck.
- **Exact solver:** Hungarian algorithm (O(n^3)) on a cost matrix where forbidden edges cost 1,000,000. If the optimum uses a forbidden edge no perfect
  matching exists. The service then runs augmenting paths to find a Hall violator (a set of givers with too few allowed recipients) and reports those names.
- **Dropout repair:** same solver, remaining participants only. A kept old pair costs 0, a new pair costs 1, so the result changes the fewest assignments.
  This is minimum-cost, hence provably minimal. Random shuffles of row and column order pick among equally cheap solutions.
  It does not promise to keep old pairs: if none can be kept, the full re-match is returned.
- Every result passes `Matcher.isValid` before it is returned, and the service commits only that result.
- `MatcherTest.minimumChangeAgreesWithExhaustiveSearch` compares the solver against brute force on 3,000 random instances.

## Concurrency
The group META item has a `rev`. Every mutation reads META, computes, then commits in one transaction conditioned on `rev` being unchanged.
Two simultaneous dropouts, a draw racing a dropout, or a profile edit racing a lock: one commits and the other gets 409.
Dropout also carries `expectedVersion` (the assignment version the organizer's screen showed). A failed transaction leaves the old state untouched.
Notifications are written in the same transaction as the new assignments, so none exist unless the reassignment committed.

## Limits
Max 45 participants per group so a draw (assignments + notifications + meta + audit) stays under the 100-action transaction limit.
Item size is not a concern: no item holds more than one person's data.
