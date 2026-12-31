# APIGuard API Contract, version 1

This file is the agreement between the server and the web app. Change this file first, then the code.

Sections 1 to 12 are version 1.0. **Section 13 is version 1.1**: build it only after the release `v1.0.0`.

- **Base path:** `/api/v1`
- **Format:** JSON in UTF-8, except the spec upload, which is `multipart/form-data`
- **Login:** `Authorization: Bearer <token>` on every endpoint marked 🔒
- **IDs:** UUID text for APIGuard's own objects. The tested API can use any type of ID; the clinic API uses whole numbers. **Times:** ISO 8601 in UTC, for example `2027-01-15T08:30:00Z`
- **Other people's data:** always `404`, never `403`, so nobody can learn that the object exists

## 1. All endpoints

| # | Method and path | Login | Purpose |
|---|---|---|---|
| 1 | `POST /auth/register` | | Create an account |
| 2 | `POST /auth/login` | | Get a token |
| 3 | `GET /me` | 🔒 | Current user |
| 4 | `POST /projects` | 🔒 | Create a project |
| 5 | `GET /projects` | 🔒 | List my projects |
| 6 | `GET /projects/{projectId}` | 🔒 | One project |
| 7 | `PUT /projects/{projectId}` | 🔒 | Update a project |
| 8 | `DELETE /projects/{projectId}` | 🔒 | Delete a project and its data |
| 9 | `PUT /projects/{projectId}/test-accounts/{slot}` | 🔒 | Save test user A or B |
| 10 | `GET /projects/{projectId}/test-accounts` | 🔒 | Which test users are saved |
| 11 | `POST /projects/{projectId}/test-accounts/{slot}/verify` | 🔒 | Try to log in to the tested API |
| 12 | `POST /projects/{projectId}/specs` | 🔒 | Upload an OpenAPI file |
| 13 | `GET /projects/{projectId}/specs` | 🔒 | List uploaded versions |
| 14 | `GET /projects/{projectId}/endpoints` | 🔒 | Endpoints of the newest version |
| 15 | `PATCH /projects/{projectId}/endpoints/{endpointId}` | 🔒 | Set the access policy |
| 16 | `POST /projects/{projectId}/requests` | 🔒 | Send one request (API client) |
| 17 | `GET /projects/{projectId}/change-reports` | 🔒 | List change reports |
| 18 | `GET /projects/{projectId}/change-reports/{reportId}` | 🔒 | Changes in one report |
| 19 | `POST /projects/{projectId}/scans` | 🔒 | Start a scan |
| 20 | `GET /projects/{projectId}/scans` | 🔒 | List scans |
| 21 | `GET /projects/{projectId}/scans/{scanId}` | 🔒 | Scan status and totals |
| 22 | `GET /projects/{projectId}/scans/{scanId}/results` | 🔒 | Every check in a scan |
| 23 | `GET /projects/{projectId}/findings` | 🔒 | List problems |
| 24 | `GET /projects/{projectId}/findings/{findingId}` | 🔒 | One problem with proof and fix |
| 25 | `PATCH /projects/{projectId}/findings/{findingId}` | 🔒 | Ignore or reopen a problem |
| 26 | `GET /projects/{projectId}/summary` | 🔒 | Simple summary for a non-technical owner |
| 27 | `DELETE /projects/{projectId}/specs/{specId}` | 🔒 | Delete one uploaded version |
| 28 | `DELETE /me` | 🔒 | Delete my account and all my data |

`GET /actuator/health` (outside the base path, no login) returns `{"status":"UP"}`. The web app uses it to wake the free server.

## 2. Shared rules

### Errors

Every error uses `application/problem+json` (RFC 9457) with a stable `code`. The web app decides by `code`, not by the text.

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are not valid.",
  "code": "VALIDATION_FAILED",
  "requestId": "b7c1f0b2-6a0d-4a51-9a63-0d1c5b1f2a11",
  "fieldErrors": [
    { "field": "baseUrl", "message": "must start with http:// or https://" }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | A field is missing or wrong |
| 400 | `SPEC_INVALID` | The file is not a valid OpenAPI 3.0 or 3.1 file. `detail` has the line number, but never text from the file |
| 400 | `SPEC_EXTERNAL_REF` | The file has a `$ref` that points outside the file |
| 400 | `SPEC_HAS_SECRETS` | The file seems to contain a password, key or token. Nothing was saved |
| 400 | `TARGET_NOT_ALLOWED` | The address is private or not in the allowed list |
| 401 | `UNAUTHENTICATED` | No token, or the token is wrong or expired |
| 401 | `BAD_CREDENTIALS` | Wrong email or password |
| 403 | `DEMO_READ_ONLY` | The public demo account used an endpoint that it may not use. It may use only `GET` endpoints and start scans (endpoint 19) |
| 404 | `NOT_FOUND` | It does not exist, or it is not yours |
| 405 | `METHOD_NOT_ALLOWED` | The path exists, but not with this method |
| 409 | `EMAIL_TAKEN` | The email already has an account |
| 409 | `SCAN_ALREADY_ACTIVE` | This project already has a scan waiting or running |
| 409 | `SPEC_UNCHANGED` | The file is the same as the newest version |
| 409 | `PROJECT_NOT_READY` | A spec or a test account is missing |
| 409 | `LIMIT_REACHED` | Too many projects (5) or spec versions (20) |
| 413 | `FILE_TOO_LARGE` | The file is larger than 2 MB |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | The body has the wrong format, for example text in place of JSON |
| 429 | `TOO_MANY_REQUESTS` | Too many tries. See the `Retry-After` header |
| 502 | `TARGET_UNREACHABLE` | The tested API did not answer correctly |
| 500 | `INTERNAL_ERROR` | Our mistake. Never show a stack trace |

### Lists

Lists take `page` (starts at 0) and `size` (1 to 100, default 20), and return:

```json
{ "items": [], "page": 0, "size": 20, "totalItems": 0, "totalPages": 0 }
```

### Fixed values

| Name | Values |
|---|---|
| slot | `A`, `B` |
| policy | `OWNER_ONLY`, `SHARED`, `PUBLIC`, `ADMIN_ONLY`, `IGNORE` |
| scope | `ALL`, `CHANGED` |
| scan status | `QUEUED`, `RUNNING`, `DONE`, `FAILED` |
| testType | `ANON_READ`, `CROSS_READ`, `CROSS_UPDATE`, `CROSS_DELETE`, `LIST_LEAK`, `ADMIN_ACCESS` |
| verdict | `VULNERABLE`, `SAFE`, `UNSURE`, `SKIPPED` |
| finding type | `MISSING_AUTH`, `BOLA_READ`, `BOLA_UPDATE`, `BOLA_DELETE`, `LIST_LEAK`, `ADMIN_ACCESS` |
| severity | `CRITICAL`, `HIGH` |
| finding status | `OPEN`, `FIXED`, `IGNORED` |
| change level | `BREAKING`, `WARNING`, `SAFE` |

## 3. Account

### 1. POST /auth/register

```json
{ "email": "nimal@example.com", "password": "a-long-password" }
```

`201`:

```json
{ "id": "6f1c2a54-1f0b-4a57-8f7e-0c7f2f6f1a01", "email": "nimal@example.com" }
```

Rules: valid email up to 254 characters; password at least 10 characters and at most 72 bytes in UTF-8. Errors: `VALIDATION_FAILED`, `EMAIL_TAKEN`, `TOO_MANY_REQUESTS`.

### 2. POST /auth/login

Request: the same fields as register. `200`:

```json
{ "accessToken": "eyJhbGciOi...", "tokenType": "Bearer", "expiresIn": 3600 }
```

Errors: `BAD_CREDENTIALS` (same text for an unknown email and a wrong password), `TOO_MANY_REQUESTS`.

### 3. GET /me 🔒

`200`: the same body as register.

### 28. DELETE /me 🔒

```json
{ "password": "a-long-password" }
```

`204`. It deletes the account, all projects and everything in them, and old tokens stop working. Errors: `BAD_CREDENTIALS`, `TOO_MANY_REQUESTS`, `DEMO_READ_ONLY`, `SCAN_ALREADY_ACTIVE`.

## 4. Projects

### 4. POST /projects 🔒

```json
{
  "name": "Clinic API",
  "baseUrl": "http://localhost:8081",
  "login": {
    "path": "/auth/login",
    "bodyTemplate": "{\"email\":\"{{username}}\",\"password\":\"{{password}}\"}",
    "tokenPointer": "/token"
  }
}
```

- `login` tells APIGuard how to log in to the **tested** API.
- `bodyTemplate` is JSON text. The server replaces `{{username}}` and `{{password}}` with JSON-escaped values.
- `bodyTemplate` must contain `{{username}}` and `{{password}}`. A password, key or token written directly in it gives `VALIDATION_FAILED`. It is saved encrypted.
- `tokenPointer` is a JSON Pointer (RFC 6901) to the token in the login answer.

`201` with a `Location` header:

```json
{
  "id": "0b6c9b1e-5b0a-4f5e-9a55-2f7f4f0a7c10",
  "name": "Clinic API",
  "baseUrl": "http://localhost:8081",
  "login": {
    "path": "/auth/login",
    "bodyTemplate": "{\"email\":\"{{username}}\",\"password\":\"{{password}}\"}",
    "tokenPointer": "/token"
  },
  "latestSpecVersion": null,
  "openFindings": 0,
  "createdAt": "2027-01-15T08:30:00Z"
}
```

Errors: `VALIDATION_FAILED`, `TARGET_NOT_ALLOWED`, `LIMIT_REACHED`.

### 5 to 8. List, read, update, delete 🔒

- `GET /projects` → `200`, a list of the object above.
- `GET /projects/{projectId}` → `200`, the object above.
- `PUT /projects/{projectId}` → same body as create, `200`. If `baseUrl` changes, both saved test accounts are deleted, so passwords are never sent to a new address.
- `DELETE /projects/{projectId}` → `204`, or `409 SCAN_ALREADY_ACTIVE`.

## 5. Test accounts

### 9. PUT /projects/{projectId}/test-accounts/{slot} 🔒

```json
{ "username": "patient.a@example.com", "password": "Patient-A-2027" }
```

`204`. Both values are saved encrypted. A and B must be two different normal users, not admins. If the other slot has the same username: `400 VALIDATION_FAILED`. With the same user in both slots, every record would look like a leak.

### 10. GET /projects/{projectId}/test-accounts 🔒

`200`. The password is never returned.

```json
{
  "items": [
    { "slot": "A", "username": "patient.a@example.com" },
    { "slot": "B", "username": "patient.b@example.com" }
  ]
}
```

### 11. POST /projects/{projectId}/test-accounts/{slot}/verify 🔒

No body. `200`:

```json
{ "ok": false, "reason": "TOKEN_NOT_FOUND", "targetStatus": 200 }
```

`reason` is `null`, `LOGIN_REJECTED` or `TOKEN_NOT_FOUND`. If the API cannot be reached: `502 TARGET_UNREACHABLE`.

## 6. OpenAPI files and endpoints

### 12. POST /projects/{projectId}/specs 🔒

`multipart/form-data` with the part `file` (`.json`, `.yaml` or `.yml`, up to 2 MB) and the optional part `examplesAreMadeUp` (`true` or `false`, default `false`). `201`:

```json
{
  "id": "a2d0c1f3-8f0d-4b55-a4a5-1f1a5c1d9e20",
  "versionNo": 2,
  "endpointCount": 20,
  "changeReportId": "c9e1a7d2-3b0f-4c11-8f3e-7a5b2d4c6e30",
  "warnings": ["GET /reports/{id} has no response schema"],
  "createdAt": "2027-01-15T09:00:00Z"
}
```

`changeReportId` is `null` for the first version. If the file says that no endpoint needs login, `warnings` must say so, because then nothing would be tested. Errors: `SPEC_INVALID`, `SPEC_EXTERNAL_REF`, `SPEC_UNCHANGED`, `SPEC_HAS_SECRETS`, `FILE_TOO_LARGE`, `LIMIT_REACHED`.

**Secret check.** The server checks the file before it saves anything. `400 SPEC_HAS_SECRETS` shows where to look, as a JSON Pointer, but never the value:

```json
{
  "type": "about:blank",
  "title": "The file may contain secrets",
  "status": 400,
  "detail": "Remove these values from your OpenAPI file and import it again. Nothing was saved.",
  "code": "SPEC_HAS_SECRETS",
  "requestId": "b7c1f0b2-6a0d-4a51-9a63-0d1c5b1f2a11",
  "fieldErrors": [
    { "field": "/components/schemas/Login/example/token", "message": "SECRET: looks like a real token" },
    { "field": "/components/schemas/Login/example/password", "message": "SUSPICIOUS: a value under the name 'password'" }
  ]
}
```

With `examplesAreMadeUp=true`, `SUSPICIOUS` values are accepted. `SECRET` values are always refused. If a real secret was in the file, the user should also change that secret, because other people may have seen the file.

The file is saved encrypted. No endpoint returns the whole file.

### 27. DELETE /projects/{projectId}/specs/{specId} 🔒

`204`, or `409 SCAN_ALREADY_ACTIVE`. It deletes the file, its endpoints and every change report that uses it. If it was the newest version, the version before it becomes the newest. Version numbers are never used again.

Old scans and findings stay, and their `specVersionNo` becomes `null`. To delete everything, delete the project.

### 13. GET /projects/{projectId}/specs 🔒

`200`, a list of `{ id, versionNo, endpointCount, createdAt }`, newest first.

### 14. GET /projects/{projectId}/endpoints 🔒

Optional filters: `method`, `policy`, `q` (text in the path). `200`, a list of:

```json
{
  "id": "d4f7b2a1-0c3e-4d5f-8a6b-9c0d1e2f3a40",
  "method": "GET",
  "path": "/appointments/{id}",
  "operationId": "getAppointment",
  "requiresAuth": true,
  "policy": "OWNER_ONLY",
  "policySource": "SUGGESTED",
  "fixtureValue": null,
  "linkedCreatePath": "/appointments",
  "lastVerdict": "VULNERABLE"
}
```

- `policySource` is `SUGGESTED` or `USER`.
- `lastVerdict` is the worst result in the last finished scan **that included this endpoint**: `VULNERABLE`, then `UNSURE`, `SAFE`, `SKIPPED`. So a `CHANGED` scan does not erase the older results of other endpoints. It is `null` if never scanned.

### 15. PATCH /projects/{projectId}/endpoints/{endpointId} 🔒

Send only what changes:

```json
{ "policy": "SHARED", "fixtureValue": null }
```

`200`, the endpoint object. The setting is saved by method and path, so it stays after the next upload.

## 7. API client

The request and the answer are never saved.

### 16. POST /projects/{projectId}/requests 🔒

```json
{
  "method": "GET",
  "path": "/appointments/101",
  "query": {},
  "headers": { "Accept": "application/json" },
  "body": null,
  "authAs": "A"
}
```

- `method`: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`.
- `path` must start with one `/`. The server always adds the project's `baseUrl`; the user cannot send a full address here.
- `authAs`: `A`, `B` or `NONE`.
- Not allowed in `headers`: `Host`, `Content-Length`, `Connection`, `Transfer-Encoding`, `Authorization`.

`200` even when the tested API answers with an error, because our own call worked:

```json
{
  "status": 200,
  "durationMs": 43,
  "headers": { "content-type": "application/json" },
  "body": "{\"id\":101,\"note\":\"Check-up\"}",
  "truncated": false
}
```

Errors: `VALIDATION_FAILED`, `TARGET_NOT_ALLOWED`, `PROJECT_NOT_READY`, `TARGET_UNREACHABLE`.

## 8. Change reports

### 17. GET /projects/{projectId}/change-reports 🔒

`200`, a list of `{ id, fromVersionNo, toVersionNo, breaking, warning, safe, createdAt }`, newest first.

### 18. GET /projects/{projectId}/change-reports/{reportId} 🔒

```json
{
  "id": "c9e1a7d2-3b0f-4c11-8f3e-7a5b2d4c6e30",
  "fromVersionNo": 1,
  "toVersionNo": 2,
  "breaking": 1,
  "warning": 0,
  "safe": 1,
  "changes": [
    {
      "code": "C03",
      "level": "BREAKING",
      "method": "GET",
      "path": "/appointments/{id}",
      "field": "doctorId",
      "detail": "Response field type changed from integer to string"
    },
    {
      "code": "C10",
      "level": "SAFE",
      "method": "PUT",
      "path": "/reports/{id}",
      "field": null,
      "detail": "New endpoint"
    }
  ],
  "createdAt": "2027-01-15T09:00:00Z"
}
```

The codes C01 to C11 are explained in section 7 of `CLAUDE.md`.

## 9. Scans

### 19. POST /projects/{projectId}/scans 🔒

```json
{ "scope": "ALL", "includeWrites": true }
```

- `CHANGED` tests only the endpoints that changed in the newest version. If there is no change report, it returns `409 PROJECT_NOT_READY`. It cannot see a bug that was added without changing the OpenAPI file, so use `ALL` before a release.
- `includeWrites: false` skips update and delete tests. A still creates test data, because the read tests need it.

`202` with a `Location` header. The scan runs in the background:

```json
{ "id": "e5a8c3b2-1d4f-4e6a-9b7c-0d1e2f3a4b60", "status": "QUEUED" }
```

Errors: `PROJECT_NOT_READY`, `SCAN_ALREADY_ACTIVE`.

### 20. GET /projects/{projectId}/scans 🔒

`200`, a list of the object below, newest first.

### 21. GET /projects/{projectId}/scans/{scanId} 🔒

The web app asks again every 2 seconds until the status is `DONE` or `FAILED`.

```json
{
  "id": "e5a8c3b2-1d4f-4e6a-9b7c-0d1e2f3a4b60",
  "status": "DONE",
  "scope": "ALL",
  "includeWrites": true,
  "specVersionNo": 2,
  "totals": { "vulnerable": 1, "safe": 14, "unsure": 1, "skipped": 4 },
  "requestCount": 61,
  "driftCount": 0,
  "error": null,
  "startedAt": "2027-01-15T09:05:00Z",
  "finishedAt": "2027-01-15T09:05:21Z"
}
```

The numbers are only an example. `error` is a short safe text when the status is `FAILED`. `driftCount` stays 0 until the optional drift check is built.

### 22. GET /projects/{projectId}/scans/{scanId}/results 🔒

Optional filter: `verdict`. `200`, a list of:

```json
{
  "method": "GET",
  "path": "/reports/{id}",
  "testType": "CROSS_READ",
  "verdict": "UNSURE",
  "reason": "BASELINE_FAILED",
  "message": "User A could not create test data, so this check was not possible."
}
```

`reason` is `null` or one of `BASELINE_FAILED`, `B_CONTROL_FAILED`, `LIST_INCOMPLETE`, `CANNOT_VERIFY`, `NO_MATCHING_TEST`, `NO_RESOURCE_LINK`, `NESTED_PATH`, `POLICY`, `WRITES_OFF`, `UNEXPECTED_STATUS`, `TIMEOUT`, `REQUEST_LIMIT`.

## 10. Findings

### 23. GET /projects/{projectId}/findings 🔒

Optional filters: `status`, `severity`. `200`, a list of `{ id, type, severity, method, path, status, title, updatedAt }`, worst first.

### 24. GET /projects/{projectId}/findings/{findingId} 🔒

```json
{
  "id": "f6b9d4c3-2e5a-4f7b-8c8d-1e2f3a4b5c70",
  "type": "BOLA_READ",
  "severity": "HIGH",
  "method": "GET",
  "path": "/appointments/{id}",
  "status": "OPEN",
  "title": "A user can read another user's data",
  "simpleExplanation": "User B opened a record that belongs to user A.",
  "howToFix": "Before returning the record, check that its owner is the logged-in user. Return 404 if it is not.",
  "evidence": [
    {
      "step": 1,
      "actor": "A",
      "action": "Created a record",
      "request": "POST /appointments",
      "status": 201,
      "responseSnippet": "{\"id\":101,\"note\":\"apg-7f3k9q2m\"}"
    },
    {
      "step": 2,
      "actor": "B",
      "action": "Opened A's record",
      "request": "GET /appointments/101",
      "status": 200,
      "responseSnippet": "{\"id\":101,\"note\":\"apg-7f3k9q2m\"}"
    }
  ],
  "proof": "B's response contains A's secret marker apg-7f3k9q2m.",
  "updatedAt": "2027-01-15T09:05:21Z"
}
```

### 25. PATCH /projects/{projectId}/findings/{findingId} 🔒

```json
{ "status": "IGNORED" }
```

Only `IGNORED` and `OPEN` are allowed. Only a scan can set `FIXED`. `200`, the finding object.

## 11. Owner summary

### 26. GET /projects/{projectId}/summary?lang=en 🔒

`lang` is `en` or `si`. `200`:

```json
{
  "projectName": "Clinic API",
  "light": "RED",
  "headline": "1 privacy problem needs to be fixed.",
  "checksRun": 16,
  "checksSkipped": 4,
  "ignoredProblems": 0,
  "problems": [
    {
      "text": "One user can read another user's appointments.",
      "action": "Ask your developer to fix this before launch.",
      "severity": "HIGH"
    }
  ],
  "note": "This test finds certain types of problems. It does not prove that the system is completely safe.",
  "lastScanAt": "2027-01-15T09:05:21Z"
}
```

| light | Meaning |
|---|---|
| `RED` | At least one open problem |
| `YELLOW` | No open problem, but at least one check was unsure |
| `GREEN` | No open problem and nothing unsure |
| `GREY` | No finished scan yet, or the last scan ran no checks |

`checksRun` counts vulnerable, safe and unsure checks. It does not count skipped ones. All numbers and the light use the newest result of each endpoint, not only the last scan. The page always shows `checksSkipped` and `ignoredProblems`, so GREEN cannot hide them.

## 12. Command line tool

The CLI uses the same engine but no server and no database.

```bash
java -jar apiguard.jar scan --config apiguard.yml --out report.json --fail-on HIGH
```

| Option | Default | Meaning |
|---|---|---|
| `--config` | `apiguard.yml` | Settings file |
| `--out` | `report.json` | Where to write the report |
| `--scope` | `ALL` | `ALL` or `CHANGED`. `CHANGED` needs `baselineSpec` |
| `--fail-on` | `HIGH` | `HIGH` (all problems) or `CRITICAL` (only critical ones) |
| `--include-bodies` | off | Put parts of the tested API's answers into the report. For local use only |
| `--fail-on-breaking` | off | Also fail on a breaking change. Needs `baselineSpec` |

```yaml
# apiguard.yml: safe to commit, because passwords come from the environment
spec: http://localhost:8081/v3/api-docs     # a file path, or a URL with the same host and port as baseUrl
baselineSpec: openapi-main.json             # optional, turns on the change check
baseUrl: http://localhost:8081
allowPrivateTargets: true
includeWrites: true
login:
  path: /auth/login
  bodyTemplate: '{"email":"{{username}}","password":"{{password}}"}'
  tokenPointer: /token
accounts:
  A: { usernameEnv: APIGUARD_A_USER, passwordEnv: APIGUARD_A_PASS }
  B: { usernameEnv: APIGUARD_B_USER, passwordEnv: APIGUARD_B_PASS }
policies:
  - { method: GET, path: "/doctors", policy: PUBLIC }
fixtures:                                   # optional example from another API, for endpoints without a create endpoint. Read tests only
  - { method: GET, path: "/invoices/{id}", value: "55" }
```

| Exit code | Meaning |
|---|---|
| 0 | Finished, nothing at or above `--fail-on` |
| 1 | At least one problem at or above `--fail-on`, or a breaking change when `--fail-on-breaking` is used |
| 2 | Wrong settings or command |
| 3 | The scan could not finish: the API did not answer, a login failed, a limit was reached, or **no check gave a clear answer** |

A scan that could not finish must never return 0, because a broken check would look like a pass.

- "No check gave a clear answer" means that there is no `SAFE` and no `VULNERABLE` result. The only exception is `--scope CHANGED` when nothing changed: that returns 0 and says "No changed endpoints".
- If codes 1 and 3 are both possible, return 3. The report still lists the problems that were found.
- The screen always shows the number of unsure and skipped checks.

### The report file

`report.json` is used by the GitHub check and by our measured results, so its format is fixed:

```json
{
  "reportVersion": 1,
  "toolVersion": "1.0.0",
  "baseUrl": "http://localhost:8081",
  "scope": "ALL",
  "finished": true,
  "exitCode": 1,
  "startedAt": "2027-01-15T09:05:00Z",
  "finishedAt": "2027-01-15T09:05:21Z",
  "requestCount": 61,
  "totals": { "vulnerable": 1, "safe": 14, "unsure": 1, "skipped": 4 },
  "changes": [],
  "results": [
    {
      "method": "GET",
      "path": "/appointments/{id}",
      "testType": "CROSS_READ",
      "verdict": "VULNERABLE",
      "reason": null,
      "message": "User B opened a record that belongs to user A."
    }
  ],
  "findings": [
    {
      "type": "BOLA_READ",
      "severity": "HIGH",
      "method": "GET",
      "path": "/appointments/{id}",
      "title": "A user can read another user's data",
      "howToFix": "Before returning the record, check that its owner is the logged-in user. Return 404 if it is not.",
      "proof": "B's response contains A's secret marker apg-7f3k9q2m.",
      "evidence": []
    }
  ]
}
```

`results` uses the format of endpoint 22, `evidence` the format of endpoint 24, and `changes` the format of endpoint 18. Passwords and tokens never appear in it. `responseSnippet` is `null` unless `--include-bodies` is used, because a report is often shared or uploaded.

The CLI sends nothing to the APIGuard website. If the OpenAPI file seems to contain a secret, the CLI shows a warning with the place and continues.

## 13. Version 1.1

Version 1.1 only **adds** things, so the base path stays `/api/v1` and old requests still work. There are still 28 endpoints. A client must ignore fields and fixed values that it does not know.

### 13.1 New fixed values

| Name | New values |
|---|---|
| testType | `CROSS_QUERY`, `CROSS_PARENT` |
| finding type | `BOLA_QUERY`, `BOLA_PARENT` (both `HIGH`) |
| query ID source | `USER_ID`, `RESOURCE_ID`, `FIXTURE`, `NONE` |
| scan result reason | `NO_QUERY_VALUE` |

`NESTED_PATH` now means three or more IDs in the path.

### 13.2 Projects (endpoints 4 to 7)

`login` has one new optional field, a JSON Pointer to the user's ID in the login answer:

```json
{
  "path": "/auth/login",
  "bodyTemplate": "{\"email\":\"{{username}}\",\"password\":\"{{password}}\"}",
  "tokenPointer": "/token",
  "userIdPointer": "/userId"
}
```

### 13.3 Endpoint settings (endpoints 14 and 15)

The endpoint object has two new fields:

```json
{
  "queryIds": [
    { "name": "patientId", "source": "USER_ID", "sourceType": "SUGGESTED", "fixtureValue": null }
  ],
  "bodyValues": { "cropId": 1 }
}
```

- `PATCH` accepts both fields. Each one replaces the whole old list or object.
- `fixtureValue` is required when `source` is `FIXTURE`, and must be `null` otherwise.
- `bodyValues` are used for these fields instead of made-up values. They are not encrypted, so never put a secret here.

### 13.4 Results and findings (endpoints 22 to 24)

Both objects have a new field, `param`: the name of the tested query ID, or `null`.

```json
{
  "method": "GET",
  "path": "/appointments/search",
  "param": "patientId",
  "testType": "CROSS_QUERY",
  "verdict": "VULNERABLE",
  "reason": null,
  "message": "User B used user A's patientId and received user A's data."
}
```

### 13.5 Command line tool

```bash
java -jar apiguard.jar scan --config apiguard.yml --out report.json --sarif apiguard.sarif --fail-on HIGH
```

New option `--summary-only`: the screen shows only the numbers, without paths, and no `report.json` is written. SARIF still works.

New settings:

```yaml
specFile: docs/openapi.json                 # file in your repository, needed for --sarif
login:
  userIdPointer: /userId
queryIds:
  - { method: GET, path: /appointments/search, name: patientId, source: USER_ID }
bodyValues:
  - { method: POST, path: /crops, values: { cropId: 1 } }
```

`--sarif` without `specFile` gives exit code 2. With exit code 3, no SARIF file is written.

### 13.6 The SARIF file

A short example:

```json
{
  "$schema": "https://json.schemastore.org/sarif-2.1.0.json",
  "version": "2.1.0",
  "runs": [
    {
      "tool": {
        "driver": {
          "name": "APIGuard",
          "version": "1.1.0",
          "rules": [
            {
              "id": "BOLA_READ",
              "shortDescription": { "text": "A user can read another user's data" },
              "help": { "text": "Check that the record belongs to the logged-in user." },
              "properties": { "security-severity": "8.0", "tags": ["security"] }
            }
          ]
        }
      },
      "results": [
        {
          "ruleId": "BOLA_READ",
          "level": "error",
          "message": { "text": "GET /appointments/{id}: user B read a record that belongs to user A." },
          "locations": [
            {
              "physicalLocation": {
                "artifactLocation": { "uri": "docs/openapi.json" },
                "region": { "startLine": 42 }
              }
            }
          ],
          "partialFingerprints": { "primaryLocationLineHash": "3f1c9a7be2d04c55" }
        }
      ]
    }
  ]
}
```

### 13.7 The GitHub Action

| Input | Required | Default | Meaning |
|---|---|---|---|
| `config` | no | `apiguard.yml` | Settings file |
| `version` | no | The version of the action | APIGuard version, exact |
| `fail-on` | no | `HIGH` | `CRITICAL` or `HIGH` |
| `fail-on-breaking` | no | `false` | Also fail on breaking changes |
| `summary-only` | no | `false` | Show only the numbers in the log, and give no report file. Use this in a public repository with a private API |

| Output | Meaning |
|---|---|
| `report` | Path of the JSON report, or empty with `summary-only` |
| `sarif` | Path of the SARIF file, or empty |

How another developer uses it:

```yaml
name: API access check
on: [pull_request]
permissions:
  contents: read
  security-events: write
jobs:
  access:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v6
      - run: docker compose up -d --wait        # start a TEST copy of your API
      - uses: your-name/apiguard-action@v1
        id: apiguard
        env:
          APIGUARD_A_USER: ${{ secrets.APIGUARD_A_USER }}
          APIGUARD_A_PASS: ${{ secrets.APIGUARD_A_PASS }}
          APIGUARD_B_USER: ${{ secrets.APIGUARD_B_USER }}
          APIGUARD_B_PASS: ${{ secrets.APIGUARD_B_PASS }}
      - uses: github/codeql-action/upload-sarif@v4
        if: always() && steps.apiguard.outputs.sarif != ''
        with:
          sarif_file: ${{ steps.apiguard.outputs.sarif }}
          category: apiguard
```

- **In a public repository, everyone can read the log, and signed-in users can download uploaded reports.** Use `summary-only: true` if your problems should not be public before you fix them.
- Check the newest version of each action, and pin it to a commit SHA in real projects.
- Pull requests from forks do not receive secrets and cannot upload SARIF. Use made-up accounts from the test data for them, and skip the upload.
- Security alerts on GitHub work for public repositories. Private ones need a paid GitHub feature.
