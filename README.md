# Spring Playground App

Maven multi-module Spring project with centralized Spring Boot BOM management.

## Modules

- `customer-service`: reusable library packaged as a JAR.
- `mock`: seeds sample customers only when the `dev` Spring profile is active.
- `web-app`: Spring Web executable application that depends on `customer-service`.

## Dependency management

The root POM is a Maven reactor and imports the Spring Boot BOM, so Spring dependency versions are managed centrally. `web-app` depends on `customer-service` and `mock`; Maven builds these modules first when you use `-am` ("also make"). Spring Boot starters bring in their required transitive libraries. H2 and the PostgreSQL JDBC driver are runtime dependencies; the test starter is test-only.

Maven resolves libraries from its local cache (`~/.m2/repository`) and configured remote repositories. A clean machine needs repository access for the initial download; subsequent builds can reuse the cache. The executable JAR includes runtime dependencies, but excludes test-scoped dependencies.

The default profile is `prod` and requires `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD`; without them, startup fails instead of silently falling back to an embedded database. For PostgreSQL, `DATABASE_URL` has the form `jdbc:postgresql://<host>:5432/<database>`. Supply all three values through deployment configuration or a secrets manager, not source control. This sample's H2 database and demo records are for local development, not production.

## Build

```bash
mvn clean verify
```

The production-profile integration test starts a PostgreSQL container, so Docker must be available when running the full verification.

## Development container

Open the repository in a VS Code development container to get Java 25, Maven,
and Node.js 26.15.0. The container installs the Angular dependencies when created
and forwards ports 8080 (Spring Boot) and 4200 (Angular).
Docker is not installed in the container; Docker is required separately for
Testcontainers verification and the optional Keycloak service.

## OIDC security

The API is a stateless OAuth2 resource server. The `prod` profile validates bearer JWTs for signature, issuer, expiry, and the configured API audience. `GET /api/customers/{id}` requires the `customers.read` scope; `POST /api/customers/validate` requires `customers.validate`; `POST /api/customers` requires `customers.write`. Nevis production tokens must use this scope contract, or the authorization mapping must be adjusted to match Nevis claims.

The `dev` profile uses an in-process mock JWT decoder and does not require Keycloak. Any bearer token is accepted locally and receives `customers.read`, `customers.validate`, and `customers.write` scopes:

```bash
curl -H 'Authorization: Bearer dev-token' http://localhost:8080/api/customers/42
```

Keycloak is optional for local development and is only needed when testing real OIDC discovery and issued tokens:

```bash
docker compose up -d keycloak
```

Then run the app with the `dev` profile as described below. The local realm issues both customer scopes and the `spring-playground-api` audience. Get a local service token with:

```bash
curl -X POST http://localhost:8180/realms/spring-dev/protocol/openid-connect/token \
  -d grant_type=client_credentials \
  -d client_id=spring-playground-dev-client \
  -d client_secret=local-dev-secret
```

Use the returned `access_token` as a bearer token when calling the API. The Keycloak credentials and client secret are development-only; never use them in production.

The `test` profile also mocks `JwtDecoder` in security tests. The PostgreSQL migration test still uses Testcontainers and Docker.

Production requires `OIDC_ISSUER_URI` and `OIDC_AUDIENCE`, supplied by deployment configuration or a secrets manager. The resource server does not need a client secret. Confirm the issuer, audience, and scope names with the Nevis identity team before deployment.

## Run

For local development, explicitly activate `dev` to use H2 and load the demo records:

```bash
mvn -pl web-app -am process-resources spring-boot:run -Dspring-boot.run.profiles=dev
```

In production, use the `prod` profile and configure the required database environment variables. Flyway applies only schema migrations from `db/migration`; it does not load dev seed data.

To build the executable JAR and run it directly:

```bash
mvn clean package
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev
```

The `dev` profile uses an in-memory H2 database. The `mock` module inserts three example customers at startup only in this profile; Flyway remains responsible for schema changes. The same artifact can be promoted to production; set `SPRING_PROFILES_ACTIVE=prod` and provide database credentials from the deployment environment. Do not activate `dev` in production.

Example endpoint:

```bash
curl http://localhost:8080/api/customers/1
```

The Angular customer directory is served at `http://localhost:8080/` when
`web-app` is running. It uses `GET /api/customers` to display the customer
records; with the local `dev` profile, the UI uses `dev-token` by default.
