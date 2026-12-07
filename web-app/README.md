# Web App Module

Spring Boot web application that provides REST API endpoints for customer management.
It also serves an Angular customer directory from the application root.

## Dependencies

- **customer-service**: Reusable library for customer business logic
- **spring-boot-starter-web**: Spring Web support

## Running

```bash
mvn -pl web-app -am process-resources spring-boot:run -Dspring-boot.run.profiles=dev
```

The application will start on `http://localhost:8080`.

## API Endpoints

### Get Customer Info
```bash
GET /api/customers/{id}
curl http://localhost:8080/api/customers/1
```

### List Customers
```bash
GET /api/customers
curl -H "Authorization: Bearer dev-token" http://localhost:8080/api/customers
```

The list endpoint returns customer IDs, names, and email addresses ordered by ID.
The Angular UI loads this endpoint and requires a bearer token with the
`customers.read` scope. The `dev-token` works only with the local `dev` profile.

### Validate Customer Email
```bash
POST /api/customers/validate?email=user@example.com
curl -X POST "http://localhost:8080/api/customers/validate?email=john@example.com"
```

The Angular assets are built into Spring's static resources during the Maven
`process-resources` phase, so the UI is available at `http://localhost:8080/`
when the web application is running. To work on the Angular source directly,
run `npm install` and `npm start` from `web-app/frontend`; use the dev server's
proxy configuration when calling the Spring API.