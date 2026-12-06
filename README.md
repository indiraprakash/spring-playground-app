# Spring Playground App

Maven multi-module Spring project with centralized Spring Boot BOM management.

## Modules

- `customer-service`: reusable library packaged as a JAR.
- `web-app`: Spring Web executable application that depends on `customer-service`.

## Build

```bash
mvn clean verify
```

## Run

```bash
mvn -pl web-app spring-boot:run
```

The application starts on `http://localhost:8080`.

To build the executable JAR and run it directly:

```bash
mvn clean package
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar
```

For the in-memory H2 development database and Flyway seed data:

```bash
java -jar web-app/target/web-app-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev
```

To start with the in-memory H2 development database and Flyway seed data:

```bash
mvn -pl web-app spring-boot:run -Dspring-boot.run.profiles=dev
```

The `dev` profile creates the `customers` table and inserts three example customers.

Example endpoint:

```bash
curl http://localhost:8080/api/customers/1
```
