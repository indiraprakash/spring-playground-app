# Customer Directory UI

Angular frontend for the Spring customer service.

## Local development

Start the backend with the dev profile from the repository root:

```bash
mvn -pl web-app -am process-resources spring-boot:run -Dspring-boot.run.profiles=dev
```

In another terminal, run the Angular dev server:

```bash
npm ci
npm start
```

Open `http://localhost:4200`. The dev server proxies `/api` requests to the
Spring application at `http://localhost:8080`.

The UI uses `dev-token` by default, which is accepted only by the backend's
`dev` profile. For other environments, enter a valid bearer token with the
`customers.read` scope.

## Production build

`mvn -pl web-app package` builds the Angular assets into Spring's static
resources. The bundled UI is then served from `http://localhost:8080/`.
