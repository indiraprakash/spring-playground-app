# Web App Module

Spring Boot web application that provides REST API endpoints for customer management.
It also serves an Angular customer directory from the application root.

## Dependencies

- **customer-service**: Reusable library for customer business logic
- **spring-boot-starter-web**: Spring Web support

## Running

Build the modules from the repository root, then launch the executable JAR. The
VS Code dev container starts Keycloak automatically; outside it, start Keycloak
first with `docker compose up -d keycloak`.

```bash
mvn -pl web-app -am package -DskipTests
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev
```

The application will start on `http://localhost:8080`.

## API Endpoints

### Get Customer Info
```bash
GET /api/customers/{id}
curl -H "Authorization: Bearer scopes-customers.read" http://localhost:8080/api/customers/1
```

### List Customers
```bash
GET /api/customers
curl -H "Authorization: Bearer scopes-customers.read" http://localhost:8080/api/customers
```

The list endpoint returns customer IDs, names, and email addresses ordered by ID.
API clients can call this endpoint with a bearer token that has the
`customers.read` scope. The Angular UI uses OIDC login and a server-side session;
it does not handle or display access tokens.

### Live Customer Updates

`GET /api/customers/events` is an authenticated Server-Sent Events stream and
requires the `customers.read` scope. It sends a `customer-changed` notification
after customer creation or retention cleanup; the event contains no customer
details, so clients can refetch the authorized customer list. The stream sends
an initial notification and periodic keepalives. Notifications are currently
published only within one application instance; deployments with multiple
instances need shared event distribution.

### Create a Customer
```bash
POST /api/customers
curl -X POST -H "Authorization: Bearer scopes-customers.write" \
  -H "Content-Type: application/json" \
  -d '{"name":"Jane Doe","email":"jane@example.com"}' \
  http://localhost:8080/api/customers
```

Customer creation requires the `customers.write` scope. The Angular UI provides
a form for entering a customer's name and email address.

### Validate Customer Email
```bash
POST /api/customers/validate?email=user@example.com
curl -X POST -H "Authorization: Bearer scopes-customers.validate" \
  "http://localhost:8080/api/customers/validate?email=john@example.com"
```

The Angular assets are built into Spring's static resources during the Maven
`process-resources` phase, so the UI is available at `http://localhost:8080/`
when the web application is running. To work on the Angular source directly,
run `npm ci` and `npm start` from `web-app/frontend`; the dev server proxies API
and OIDC callback routes to Spring Boot.