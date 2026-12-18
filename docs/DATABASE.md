# DynamoDB schema

One table, `pk` (HASH) + `sk` (RANGE), on-demand, PITR and SSE on. One GSI `gsi1` (`gsi1pk`, `gsi1sk`).

| Entity | pk | sk | Notes |
|---|---|---|---|
| Group | `GROUP#{id}` | `META` | name, budget, dates, `status` (OPEN/LOCKED/DRAWN), `assignmentVersion`, `rev`, `inviteHash`, `ownerId` |
| Participant | `GROUP#{id}` | `MEMBER#{userId}` | profile, `state` ACTIVE/DROPPED, `wishlistComplete`. GSI: `gsi1pk=USER#{userId}`, `gsi1sk=GROUP#{id}` |
| Wishlist | `GROUP#{id}` | `WISHLIST#{userId}` | readable by owner and by the owner's giver only (enforced in service) |
| Exclusion | `GROUP#{id}` | `EXCL#{giver}~{recipient}` | directed |
| Assignment | `GROUP#{id}` | `ASSIGN#{giverId}` | one item per giver: `recipientId`, `version`. Read only by key built from the caller's id |
| Notification | `USER#{userId}` | `NOTIF#{iso-time}_{rand}` | newest last, paged |
| Audit | `GROUP#{id}` | `AUDIT#{iso-time}#{rand}` | actor and action only, never assignment data |
| Invitation | on META | `inviteHash` | SHA-256 of the secret. Plain code is shown once and never stored |

Access patterns: groups of a user (GSI), participants of a group (query `MEMBER#`), notifications of a user (query `NOTIF#`),
exclusions and assignments of a group (query by prefix).

Why assignments are safe here: they sit under their own sort keys and the API only ever does `GetItem(ASSIGN#{callerSub})`.
Organizer-facing responses are built from META, MEMBER and EXCL items, which carry no assignment data.
`getGroup` returns no wishlist and no recipient. The dropout response returns only the new version, not a change count.
