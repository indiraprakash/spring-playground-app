# Spring Playground App

Maven multi-module Spring project with centralized Spring Boot BOM management.

## Modules

- `customer-service`: reusable library packaged as a JAR.
- `mock`: seeds sample customers only when the `dev` Spring profile is active.
- `web-app`: Spring Web executable application that depends on `customer-service`.

## Dependency management

The root POM is a Maven reactor and imports the Spring Boot BOM, so Spring dependency versions are managed centrally. `web-app` depends on `customer-service` and `mock`; Maven builds these modules first when you use `-am` ("also make"). Spring Boot starters bring in their required transitive libraries. H2 and the PostgreSQL JDBC driver are runtime dependencies; the test starter is test-only.

Maven resolves libraries from its local cache (`~/.m2/repository`) and configured remote repositories. A clean machine needs repository access for the initial download; subsequent builds can reuse the cache. The executable JAR includes runtime dependencies, but excludes test-scoped dependencies.

The default profile is `prod` and requires database credentials plus OIDC
issuer, audience, client ID, and client secret settings. Missing required
settings prevent startup rather than silently falling back to development
defaults. For PostgreSQL, `DATABASE_URL` has the form
`jdbc:postgresql://<host>:5432/<database>`. Supply credentials through
deployment configuration or a secrets manager, not source control. This
sample's H2 database and demo records are for local development, not production.

## Build

```bash
mvn clean verify
```

The production-profile integration test starts a PostgreSQL container, so Docker must be available when running the full verification.

## Development container

Open the repository in a VS Code development container to get Java 25, Maven,
and Node.js 26.15.0. Outside the container, Node.js 26.15.0 is the repository
version declared in `.nvmrc`. The container installs the Angular dependencies
when created and starts Keycloak as a Compose dependency. Keycloak shares the
dev container's network namespace, so Spring can reach it at
`http://localhost:8181`; VS Code forwards ports 8080 (Spring Boot), 4200
(Angular), and 8181 (Keycloak). Docker must be available to VS Code on the host;
it is not installed inside the dev container. Docker Compose v2.24 or newer is
required. For standalone local development outside the dev container, start
Keycloak with `docker compose up -d keycloak`.

## OIDC security

The browser UI redirects unauthenticated visitors to the configured OIDC
provider and uses a Spring-backed session after login; access tokens are not
exposed to Angular. API clients can also use bearer JWTs and receive 401
responses rather than browser login redirects when unauthenticated. The `prod`
profile validates bearer JWT signature, issuer, expiry, audience, and scopes.
`GET /api/customers/{id}` and `GET /api/customers` require `customers.read`;
`POST /api/customers/validate` requires `customers.validate`; and
`POST /api/customers` requires `customers.write`. Nevis production tokens must
use this scope contract, or the authorization mapping must be adjusted to match
Nevis claims.

The `dev` profile keeps an in-process mock JWT decoder for local API clients.
The Angular UI uses the local Keycloak realm and does not ask users to paste a
token.

For production, configure `DATABASE_URL`, `DATABASE_USERNAME`,
`DATABASE_PASSWORD`, `OIDC_ISSUER_URI`, `OIDC_AUDIENCE`, `OIDC_CLIENT_ID`, and
`OIDC_CLIENT_SECRET` through deployment settings or a secrets manager. Do not
store production credentials in source control.

For local API-client testing, the dev profile accepts mock bearer tokens only
when they explicitly declare the scopes to grant:

```bash
curl -H 'Authorization: Bearer scopes-customers.read' http://localhost:8080/api/customers/42
```

The VS Code dev container starts Keycloak automatically. Outside the dev
container, start Keycloak before running the application with the `dev` profile:

```bash
docker compose up -d keycloak
```

The realm contains a browser-login client and a local-only test user
(`dev-user` / `local-dev-password`). It also issues service tokens with the
`spring-playground-api` audience. To obtain a local service token for API-client
testing:

```bash
curl -X POST http://localhost:8181/realms/spring-dev/protocol/openid-connect/token \
  -d grant_type=client_credentials \
  -d client_id=spring-playground-dev-client \
  -d client_secret=local-dev-secret
```

Use the returned `access_token` as a bearer token when calling the API. The
Keycloak credentials and client secrets are development-only; never use them in
production. If Keycloak already imported the realm, recreate the container so
the new browser client and local user are imported:

```bash
docker compose down
docker compose up -d keycloak
```

In the VS Code dev container, use **Dev Containers: Rebuild Container** to
recreate its Keycloak dependency and re-import the realm.

The `test` profile also mocks `JwtDecoder` in security tests. The PostgreSQL migration test still uses Testcontainers and Docker.

Confirm the issuer, audience, client registration, and scope names with the
Nevis identity team before deployment.

## Run

For local development, build and run the backend with the `dev` profile to use
H2 and load the demo records. Keycloak starts automatically in the VS Code dev
container; outside it, start Keycloak first with `docker compose up -d keycloak`.

```bash
mvn -pl web-app -am package -DskipTests
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev
```

For Angular source development, run `npm start` in `web-app/frontend` in a
separate terminal and open `http://localhost:4200`; unauthenticated visitors are
redirected to the configured OIDC provider. The development proxy forwards API
and OIDC callback routes to Spring Boot.

In production, use the default `prod` profile and configure the required
database and OIDC environment variables. Flyway applies only schema migrations
from `db/migration`; it does not load dev seed data.

To build the executable JAR and run it directly:

```bash
docker compose up -d keycloak
mvn clean package
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev
```

The `dev` profile uses an in-memory H2 database. The `mock` module inserts three example customers at startup only in this profile; Flyway remains responsible for schema changes. The same artifact can be promoted to production; set `SPRING_PROFILES_ACTIVE=prod` and provide database credentials from the deployment environment. Do not activate `dev` in production.

Example endpoint:

```bash
curl -H "Authorization: Bearer scopes-customers.read" http://localhost:8080/api/customers/1
```

The Angular customer directory is served at `http://localhost:8080/` when
`web-app` is running. It uses `GET /api/customers` to display customer records
after the user signs in.
