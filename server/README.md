# APIGuard server

The main application. It works with accounts now. Projects and scans come next.
All endpoints and error codes are in [docs/API-CONTRACT.md](../docs/API-CONTRACT.md).

## Run it

You need Java 25 and Docker. Run these commands in the root folder of the repository.

1. Copy `.env.example` to `.env`, and change the values that say `change-me`.
2. Start the database:

```bash
docker compose up -d
```

3. Build once, and start the server on port 8080:

```bash
./mvnw install -DskipTests -pl server -am
./mvnw -pl server spring-boot:run
```

Flyway creates the tables at the first start. The data stays in Docker after a restart.

The tests start their own PostgreSQL, so Docker must be running, but your data is safe.

## Try it

Run these commands in Git Bash or another Bash terminal.

1. Create an account:

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register -H "Content-Type: application/json" \
  -d '{"email":"nimal@example.com","password":"a-long-password"}'
```

2. Log in, and ask who you are:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" \
  -d '{"email":"nimal@example.com","password":"a-long-password"}' | cut -d '"' -f 4)

curl -i http://localhost:8080/api/v1/me -H "Authorization: Bearer $TOKEN"
```

3. Look into the database. It has a hash, not a password:

```bash
docker compose exec postgres psql -U apiguard -d apiguard -c "select email, password_hash from app_user"
```

## Limits

- 5 wrong passwords for one email from one address in 15 minutes.
- 5 new accounts from one address in an hour.

Then the answer is `429`, and the `Retry-After` header says how many seconds to wait. A restart clears the counters.
