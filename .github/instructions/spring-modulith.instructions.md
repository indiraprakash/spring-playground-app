---
applyTo: "**/src/main/java/**/*.java, **/src/test/java/**/*.java, **/pom.xml"
---

# Spring Modulith guardrails

- Treat Spring Modulith application modules as package boundaries, not Maven modules. Determine the application root from the `@SpringBootApplication` class and verify which direct subpackages Modulith will discover.
- Keep each module's public API in its base package. Treat deeper packages as internal unless intentionally exposed with a named interface. Do not introduce cross-module references to internal types or dependency cycles.
- Align component scanning with the intended application root. A broad scan can discover beans outside the package structure being checked; do not assume component scanning alone establishes module boundaries.
- Before adding or upgrading Modulith, check the selected release's compatibility with the project's Spring Boot version and use the Modulith BOM to keep its artifacts aligned. Add only the runtime and test artifacts needed by the application.
- Add an architecture test using `ApplicationModules.of(Application.class).verify()` (with the actual application class) so cycles and illegal dependencies fail the test suite. Extend it only for concrete architecture rules the project needs.
- Verify that Maven actually discovers and runs the JUnit tests. A successful build that reports zero tests does not validate Modulith boundaries; check Surefire's provider/version and the test summary.
- Run the repository's prescribed Maven verification and report the exact command and outcome. Keep unrelated module, dependency, and build changes out of scope.
