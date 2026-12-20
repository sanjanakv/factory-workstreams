# Spring Boot 4.2.1 migration (branch: migration/spring-boot-4.2.1)

## Status

Not started. This branch currently matches `main` plus this file.

## Versions

| | Current (`main`) | Target |
|---|---|---|
| Spring Boot | 3.5.16 | 4.2.1 |
| Java | 21 | 21 |
| springdoc-openapi | 2.10.2 | 3.3.0 (subject to approval) |

## How work lands

- Changes arrive as small pull requests into this branch, one concern each, with tests.
- Each pull request is reviewed and approved by a named engineer.
- Nothing is deployed from this branch.
- This branch merges to `main` only after the baseline comparison (Phase 3) passes and reviewers sign off.

## Checklist

### Phase 0: Prerequisites

- [ ] Pin the build and runtime JDK to 21.
- [ ] Capture a baseline on 3.5.16:
  - [ ] Full test run with reports
  - [ ] Dependency tree
  - [ ] SBOM
  - [ ] Saved `/v3/api-docs`
  - [ ] Golden responses for the API examples in `README.md`

### Phase 1: Build

- [ ] Parent `spring-boot-starter-parent` 3.5.16 to 4.2.1 in `pom.xml`.
- [ ] `spring-boot-starter-web` to `spring-boot-starter-webmvc`.
- [ ] Per-technology test starters.
- [ ] springdoc-openapi 2.10.2 to 3.3.0.
- [ ] Temporary `spring-boot-properties-migrator` (remove before merge).
- [ ] Build rule keeping Jackson 2 databind off the main classpath.

### Phase 2: Code and tests

- [ ] Port `GlobalExceptionHandler` (`src/main/java/com/example/crm/error/GlobalExceptionHandler.java`) to Jackson 3 exception types.
- [ ] Replace `org.springframework.lang.Nullable` with JSpecify annotations.
- [ ] Update the `@WebMvcTest` import in the controller tests.
- [ ] Move `CrmEndToEndTest` and `StaticUiTest` (`src/test/java/com/example/crm/`) off `TestRestTemplate`.
- [ ] Apply the `JsonNode` method renames in `CrmEndToEndTest`.

### Phase 3: Verify against the baseline

- [ ] Golden responses, error formats and edge-case request bodies match the baseline.
- [ ] OpenAPI diff reviewed by the API owner.
- [ ] Static UI and Swagger UI smoke test.
- [ ] Same test count as the baseline, none skipped.
- [ ] Validation messages under the pinned locale and under a non-English `Accept-Language`.
- [ ] Run through a reverse proxy (`Location` header, Swagger UI redirect).
- [ ] Errors that bypass the controller advice.

### Phase 4: Runtime settings

- [ ] Forwarded-header strategy per environment.
- [ ] Pinned JVM locale.
- [ ] `crm.seed` off outside development.
- [ ] Decide Swagger UI and `/v3/api-docs` exposure.
