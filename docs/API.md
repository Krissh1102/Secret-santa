# API

All routes need `Authorization: Bearer <Cognito ID token>`. The caller is the token `sub`. Lists take `limit` (max 50) and `cursor`.
Errors are `{ "message": "..." }`. 404 is also returned to non-members so group existence is not revealed.

| Method and path | Who | Notes |
|---|---|---|
| POST /api/groups | any user | 201 `{groupId, inviteCode}` |
| GET /api/groups | any | paged summaries |
| GET /api/groups/{id} | member or organizer | no wishlists, no assignments |
| POST /api/groups/{id}/join | invited user | body `{code,name,city}`; 404 for a wrong code |
| POST /api/groups/{id}/invite | organizer, OPEN only | rotates the code |
| POST /api/groups/{id}/lock | organizer | `{locked}` |
| GET /api/groups/{id}/participants | member | paged |
| DELETE /api/groups/{id}/participants/{userId} | organizer, or self, before draw | |
| PUT /api/groups/{id}/profile | member | |
| PUT /api/groups/{id}/wishlist, GET .../wishlist/me | member | own wishlist only |
| GET/POST /api/groups/{id}/exclusions, DELETE .../{ruleId} | organizer, before draw | directed rules |
| POST /api/groups/{id}/draw | organizer, LOCKED only | 202; 422 with names if impossible |
| GET /api/groups/{id}/my-assignment | the giver | own recipient and wishlist |
| POST /api/groups/{id}/participants/{userId}/dropout | organizer, DRAWN | `{expectedVersion}` -> `{version}`; 409 stale, 422 impossible |
| GET /api/notifications, PATCH .../{id}/read | own | |

Status codes: 400 validation, 401 no/invalid token, 403 not allowed, 404 not found or not yours, 409 conflict or wrong state, 422 impossible draw, 429 rate limit.
There is no endpoint that returns more than one assignment.
