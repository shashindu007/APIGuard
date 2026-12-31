# Clinic API (practice API)

A small API that APIGuard tests. It runs on your own computer and uses made-up data.

**Never put real data in it, and never use these passwords anywhere else.** They are public.

## Run it

You need Java 25. Run these commands in the root folder of the repository.

1. Copy `.env.example` to `.env`.
2. Make a secret with `openssl rand -base64 32`, and write it in `.env` as `CLINIC_JWT_SECRET`. The app does not start without it.
3. Start the app:

```bash
./mvnw -pl demo/clinic-api spring-boot:run
```

The API is at `http://localhost:8081`. The data is in memory, so it starts clean after every restart.

## Accounts

| ID | Email | Password | Role |
|---|---|---|---|
| 1 | `admin@example.com` | `Clinic-Admin-2027` | Admin |
| 2 | `patient.a@example.com` | `Patient-A-2027` | Patient |
| 3 | `patient.b@example.com` | `Patient-B-2027` | Patient |

## Endpoints

| Method and path | Login | Answer |
|---|---|---|
| `POST /auth/register` | no | `201` and a new patient. Email already used: `409` |
| `POST /auth/login` | no | `200` and `{ "token": "..." }`. Wrong email or password: `401` |
| `GET /doctors` | no | `200` and all doctors |
| `POST /appointments`, `GET /appointments` | yes | Create one, or list only your own |
| `GET`, `PUT`, `DELETE /appointments/{id}` | yes | Owner only, otherwise `404` |
| `GET /appointments/search?patientId=` | yes | Your appointments, if `patientId` is your own ID, otherwise `404` |
| `POST /reports`, `GET /reports` | yes | Create one, or list only your own |
| `GET`, `DELETE /reports/{id}` | yes | Owner only, otherwise `404` |
| `POST /family-members`, `GET /family-members` | yes | Create one, or list only your own |
| `GET`, `PUT`, `DELETE /family-members/{id}` | yes | Owner only, otherwise `404` |
| `GET /admin/users` | yes | Admin only, otherwise `403` |

Create answers `201`, read, update and list answer `200`, delete answers `204`, and wrong input answers `400`.

Every other path needs a token and answers `401` without one. A token is valid for 60 minutes, or until the app restarts.

## Log in with Swagger

1. Open `http://localhost:8081/swagger-ui.html`.
2. Open `POST /auth/login`, press **Try it out**, enter an email and password from the table, and press **Execute**.
3. Copy the token from the answer, without the quotes.
4. Press **Authorize** at the top and paste it.

## Log in with curl

```bash
curl -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"patient.a@example.com","password":"Patient-A-2027"}'
```

The OpenAPI file is at `http://localhost:8081/v3/api-docs`.
