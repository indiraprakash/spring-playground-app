# Customer Directory UI

Angular frontend for the Spring customer service.

## Local development

Start Keycloak and the backend with the dev profile from the repository root:

```bash
docker compose up -d keycloak
mvn -pl web-app -am package -DskipTests
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev
```

In another terminal, run the Angular dev server:

```bash
npm ci
npm start
```

Open `http://localhost:4200`; unauthenticated visitors are redirected to the
local Keycloak realm. The dev server proxies API, OIDC, and callback routes to
Spring Boot. The browser uses a server-side session; access tokens are not
displayed or stored by the Angular UI.

## Production build

`mvn -pl web-app package` builds the Angular assets into Spring's static
resources. The bundled UI is then served from `http://localhost:8080/`.
