# Security

- **Identity:** API Gateway Cognito authorizer plus Spring resource-server JWT verification (signature via JWKS, issuer, expiry, `aud` = app client, `token_use` = id). User id is always `sub`.
- **Authorization:** in `SecretSantaService`: organizer-only actions check `ownerId`; member actions require an ACTIVE `MEMBER#` item; assignments are read by caller-derived key.
- **IDOR:** no endpoint takes the "who am I" from the client. Non-members get 404, not 403.
- **Organizer blindness:** organizer can see participants, exclusion rules (which they wrote) and wishlist-complete flags. Not wishlists, not assignments, not who changed on dropout.
  Exclusions cannot be added after the draw because rejecting one that clashes with a live draw would leak that pair.
- **Dropout:** the user's state becomes DROPPED, which fails every member check; their assignment and wishlist are deleted. A DRAWN group never returns to OPEN, and join requires OPEN, so they cannot rejoin.
- **Invites:** 128-bit random secret, only SHA-256 stored, constant-time compare, rotation invalidates old links.
- **Input:** Jakarta validation at the edge and re-validation in the service. Links must be https.
- **Logging:** no request bodies, headers or tokens are logged; API Gateway access logs record id, status, method, path, latency. Error handler logs exception type only.
- **IAM:** the function can only touch its own table and index, with the five actions it uses. No credentials in code.
- **Rate limits:** API Gateway throttle (25 rps, burst 50) plus a per-user per-instance limit in the app.
- **Transport and headers:** HTTPS only; HSTS, nosniff, frame deny via Amplify headers and Spring.

## Known gaps
- The per-user rate limiter is per Lambda instance only.
- Wishlist and profile text is stored as given; React escapes on render, and links are https-only.
- Participant names are visible to all members by design.
