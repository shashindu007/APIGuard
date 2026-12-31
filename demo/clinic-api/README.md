# Clinic API (practice API)

A small API that APIGuard tests. It runs on your own computer and uses made-up data.

**Never put real data in it, and never use these passwords anywhere else.** They are public.

It has ten security bugs on purpose. They are off until you turn them on, and only your own computer can reach the API.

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

## Bugs on purpose

APIGuard must find these bugs. We know the right answers, so we can count what it finds and what it misses.

| Bug | Endpoint | When the bug is on |
|---|---|---|
| B01 | `GET /appointments/{id}` | Another patient can read it |
| B02 | `PUT /appointments/{id}` | Another patient can change it |
| B03 | `DELETE /appointments/{id}` | Another patient can delete it |
| B04 | `GET /reports/{id}` | Another patient can read it |
| B05 | `DELETE /reports/{id}` | Another patient can delete it |
| B06 | `GET /reports` | Shows the reports of all patients |
| B07 | `GET /family-members/{id}` | Works without login |
| B08 | `PUT /family-members/{id}` | Answers `403` to another patient, but saves the change |
| B09 | `GET /appointments/search?patientId=` | Accepts the ID of another patient |
| B10 | `GET /admin/users` | Every patient can open it |

There are two ways to turn them on. Both accept `none`, `all`, or a list such as `B01,B04`.

- **At the start:** set `CLINIC_BUGS` in `.env`.
- **While the app is running:** set `CLINIC_DEMO_KEY` in `.env` before the start, and then use `PUT /demo/bugs` as in the demo below. Without a key in the settings, this endpoint answers `404`.

The bugs never change the OpenAPI file. For example, with B07 the file still says that login is required.

## Demo: open another patient's report

Start the app, and run these commands in Git Bash or another Bash terminal.

1. Write your key, and log in as both patients:

```bash
KEY="write the value of CLINIC_DEMO_KEY here"

login() {
  curl -s -X POST http://localhost:8081/auth/login -H "Content-Type: application/json" \
    -d "{\"email\":\"$1\",\"password\":\"$2\"}" | cut -d '"' -f 4
}
TOKEN_A=$(login patient.a@example.com Patient-A-2027)
TOKEN_B=$(login patient.b@example.com Patient-B-2027)
```

2. Patient A saves a private report. After a fresh start, its ID is 1:

```bash
curl -X POST http://localhost:8081/reports -H "Authorization: Bearer $TOKEN_A" \
  -H "Content-Type: application/json" -d '{"title":"Blood test","content":"Private data of A"}'
```

3. Turn on the bug, and open A's report as patient B. The answer is `200` with A's private data:

```bash
curl -X PUT http://localhost:8081/demo/bugs -H "X-Demo-Key: $KEY" \
  -H "Content-Type: application/json" -d '{"bugs":"B04"}'

curl -i http://localhost:8081/reports/1 -H "Authorization: Bearer $TOKEN_B"
```

4. Turn the bug off, and try again. The answer is `404`:

```bash
curl -X PUT http://localhost:8081/demo/bugs -H "X-Demo-Key: $KEY" \
  -H "Content-Type: application/json" -d '{"bugs":"none"}'

curl -i http://localhost:8081/reports/1 -H "Authorization: Bearer $TOKEN_B"
```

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
