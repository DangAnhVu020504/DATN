# Code review - TEST-NON-SERVICE - attempt 1

Verdict: CHANGES_REQUESTED

Scope reviewed: `feature/TEST-NON-SERVICE` working tree at baseline `30d8e24`; test, test-support, test-resource, `pom.xml`, `lombok.config`, and the GEMINI contract update. No file under `speed-backend/src/main/java` or `speed-backend/src/main/resources` was changed. Full gate evidence: 96 suites / 524 tests.

Checks performed:
- AC traceability: mapped AC-1..AC-25; AC-12 is partial because the Address and OtpCode default tests are vacuous; AC-24 is deferred to the handoff stage.
- Whole-file review: read every changed production/config/test-support/test file and the complete spec/review history.
- DRY sweep: 7 TEST-WEB files are byte-identical; 4 controller files are additions-only; no duplicate controller/filter suites or duplicate helpers found.
- Clean code: no dead production code, debug output, commented-out code, or magic test-only branches; one unused test constant found.
- Correctness: checked entity defaults/callbacks, repository ordering/filter/boundary/unique-key paths, pagination, controller status/body contracts, exception fail-fast paths, CORS/stateless behavior.
- Contract: checked controller request/response shapes, `ApiResponse` envelope, exception status/message mapping, DTO constraints/serialization, and service delegation.
- Security: checked authentication principal handling, JWT filter error paths, SecurityConfig path rules, CORS, CSRF, statelessness, and absence of `addFilters = false` / `.with(user(...))`.
- Test design: checked layer-appropriate annotations, HP/ED/EX coverage, strict stubs, matchers/captors, isolation, and AC-23 forbidden patterns.
- Conventions: checked layering, reuse inventory, TC IDs with Vietnamese `@DisplayName`, package placement, and source-scope constraints.
- Gates: ran the full gate and the targeted controller/filter gate; both pass. Ran static scans for forbidden patterns and production diffs.

Findings:
- [major] `speed-backend/src/test/java/com/speed/delivery/entity/EntityDefaultsAndLifecycleTest.java:159-162` - `TC-ENT-ADR-HP-01` calls `EntityFixtures.address(..., false)`, while the fixture explicitly calls `.isDefault(isDefault)` (`EntityFixtures.java:71,81`). The assertion `isFalse()` therefore proves the fixture argument, not the `Address` builder default. A regression changing `Address.isDefault`'s default to `true` would still pass. This makes the Address half of AC-12 meaningless. - fix: add a no-default `EntityFixtures.address(customer)` overload that omits `.isDefault(...)` (or build the entity directly) and use it only in the HP test; keep the explicit overload for the ED test.
- [major] `speed-backend/src/test/java/com/speed/delivery/entity/EntityDefaultsAndLifecycleTest.java:503-506` - `TC-ENT-OTP-HP-01` passes `"PASSWORD_RESET"` into `EntityFixtures.otpCode(...)`, while the fixture explicitly calls `.purpose(purpose)` (`EntityFixtures.java:158,162`). The assertion proves the fixture argument, not the `OtpCode` builder default. A regression changing the entity default would still pass. This makes the OtpCode half of AC-12 meaningless. - fix: add a no-default `EntityFixtures.otpCode(user, code)` overload that omits `.purpose(...)` (or build the entity directly) and use it only in the HP test; keep the three-argument overload for the ED test.
- [minor] `OrderRepositoryTest.java:240`, `OrderHistoryRepositoryTest.java:50`, `ReviewRepositoryTest.java:153`, `OtpCodeRepositoryTest.java:79`, `TransactionRepositoryTest.java:81`, `LogRepositoryTest.java:78`, `NotificationRepositoryTest.java:83` - ordering tests backdate `created_at` with `JdbcTemplate` but do not call `entityManager.clear()` before querying, contrary to spec §11.4 (`spec.md:779-780`). The current assertions inspect IDs/ordering only, so there is no present false pass, but a future timestamp assertion can read a stale managed value. - fix: clear the persistence context after the JDBC update and before the query; `LogRepositoryTest` is the only one of these suites without a `TestEntityManager`, so inject one there first.
- [minor] `speed-backend/src/test/java/com/speed/delivery/support/EntityFixtures.java:30` - `OLD_TIMESTAMP` is declared but unused; the entity test defines its own `OLD_CREATED`/`OLD_UPDATED`. This is dead test code. - fix: remove it or use it consistently in the entity test.
- [note] `speed-backend/src/test/java/com/speed/delivery/config/SecurityConfigTest.java:22` uses `MockitoExtension` and mocks, while `GEMINI.md:67-68` says config tests are direct JUnit/AssertJ. Spec §11.6.1 (`spec.md:837,840-842`) explicitly requires `authenticationManager(mockConfig)` and a mock `JwtAuthenticationFilter` constructor, so the implementation follows the approved spec. Record this spec-level exception in the handoff; no code change is required in this review.
- [note] `speed-backend/pom.xml` has two PACKAGE rules for `com.speed.delivery.dto.request` and `com.speed.delivery.dto.response`; the request package reports 0/0 executable lines after the Lombok-generated-code filter. AC-22 (`spec.md:315-317`) explicitly allows this when the handoff records it. The handoff must state the 0/0 result and why the rule passes.
- [note] `AC-11`'s H2-versus-MySQL and no-concurrency limits are documented in `spec.md:727-735`; the handoff must repeat them so the repository slices are not presented as MySQL integration tests.

AC traceability:
- AC-1 -> `skill_agent/GEMINI.md:21-104` -> static `Select-String` checks + `mvn -q clean verify`; PASS.
- AC-2 -> `speed-backend/src/test/java/com/speed/delivery/controller/ControllerTestSupport.java:16`, `speed-backend/src/test/java/com/speed/delivery/security/JwtAuthenticationFilterTest.java:29` -> targeted `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test` (92 pass); 7 byte-identical hashes + 4 additions-only files; PASS.
- AC-3 -> `AdminControllerTest.java:37`, `AuthControllerTest.java:40`, `CustomerControllerTest.java:34`, `DriverControllerTest.java:32`, `NotificationControllerTest.java:31`, `OrderControllerTest.java:43`, `ReviewControllerTest.java:29`, `VoucherControllerTest.java:35`, `WalletControllerTest.java:31` -> 84 controller tests + 8 filter tests = 92; PASS.
- AC-4 -> `ControllerTestSupport.java:23` + all controller tests -> `.principal(authentication())`, service payload assertions, `shouldHaveNoInteractions`; static scan found no `addFilters = false` / `.with(user(...))`; PASS.
- AC-5 -> `JwtAuthenticationFilterTest.java:29` -> 8 tests `JWT-F-TC01..08`; `SecurityContextHolder` cleared in `@BeforeEach`/`@AfterEach`; PASS.
- AC-6 -> `UserRepositoryTest.java:20`, `RoleRepositoryTest.java:20`, `CustomerRepositoryTest.java:22`, `RefreshTokenRepositoryTest.java:23` -> 81 repository tests pass; duplicate-key cases pass; PASS.
- AC-7 -> `DriverRepositoryTest.java:25`, `AddressRepositoryTest.java:23`, `WalletRepositoryTest.java:23`, `TransactionRepositoryTest.java:29` -> ordering/filter tests pass; Address/Transaction `EX N/A` reasons in `spec.md:822`; PASS.
- AC-8 -> `OrderRepositoryTest.java:33`, `OrderHistoryRepositoryTest.java:28`, `PaymentRepositoryTest.java:24` -> revenue, boundary, and no-row tests pass; OrderHistory `EX N/A` reason in `spec.md:822`; PASS.
- AC-9 -> `VoucherRepositoryTest.java:23`, `ReviewRepositoryTest.java:31` -> active-window/quota and average-null tests pass; PASS.
- AC-10 -> `NotificationRepositoryTest.java:26`, `OtpCodeRepositoryTest.java:24`, `LogRepositoryTest.java:24` -> newest-unused-purpose and count tests pass; `EX N/A` reasons in `spec.md:822`; PASS.
- AC-11 -> `spec.md:275-278`, `spec.md:727-735` -> documentation only; no production query changed; PASS.
- AC-12 -> `EntityDefaultsAndLifecycleTest.java:23` -> 32 entity TCs; PARTIAL: Address and OtpCode default assertions are vacuous (see first two findings).
- AC-13 -> `SecurityConfigTest.java:24` -> 4 tests; PASS.
- AC-14 -> `SecurityConfigWebTest.java:44` -> 16 tests; PASS.
- AC-15 -> `SwaggerConfigTest.java:17` -> 3 tests; PASS.
- AC-16 -> `DomainExceptionTest.java:11` -> 8 tests; PASS.
- AC-17 -> `GlobalExceptionHandlerTest.java:21` -> 10 tests; PASS.
- AC-18 -> `RequestValidationTest.java:18` -> 46 tests; PASS.
- AC-19 -> `RequestDeserializationTest.java:17` -> 6 tests; PASS.
- AC-20 -> `ResponseSerializationTest.java:17`, `ApiResponseTest.java:15` -> 17 tests; PASS.
- AC-21 -> `speed-backend/pom.xml:158-260`, `speed-backend/lombok.config` -> CLASS/PACKAGE rules only; `jacoco:check` PASS; PASS.
- AC-22 -> `mvn -q clean verify`, `speed-backend/target/site/jacoco/jacoco.csv` -> full gate PASS; 12 services >=90%, all non-service gated classes 100%, response DTO package 23/23, request DTO package 0/0 with documented AC-22 allowance; PASS.
- AC-23 -> all changed test files + static scan -> no new `@SpringBootTest`, `mockStatic`, `mockConstruction`, `Thread.sleep`, `@Commit`, `@Rollback(false)`; new methods have TC IDs and Vietnamese `@DisplayName`; PASS.
- AC-24 -> gate/coverage data are available, but `docs/handoff/TEST-NON-SERVICE.md` does not exist yet -> PENDING at the handoff stage; not a code-review failure.
- AC-25 -> `git status --short`, `git diff --name-only 30d8e24`, production diff check -> no `speed-backend/src/main/java` or `src/main/resources` changes; no `target/` tracked; PASS.

Deferred minor findings (must appear in the handoff document):
- Ordering tests missing `entityManager.clear()` after `JdbcTemplate` timestamp updates: `OrderRepositoryTest.java:240`, `OrderHistoryRepositoryTest.java:50`, `ReviewRepositoryTest.java:153`, `OtpCodeRepositoryTest.java:79`, `TransactionRepositoryTest.java:81`, `LogRepositoryTest.java:78`, `NotificationRepositoryTest.java:83`.
- Unused `EntityFixtures.OLD_TIMESTAMP` at `EntityFixtures.java:30`.

Handoff notes (non-findings):
- `SecurityConfigTest` uses Mockito because approved spec §11.6.1 requires `authenticationManager(mockConfig)` and a mock filter constructor, despite the general GEMINI config-test wording.
- The request DTO package has 0/0 executable lines after Lombok filtering; AC-22 explicitly permits the passing zero-total rule when the handoff records it.
- AC-11's H2-versus-MySQL and no-concurrency limits must be repeated in the handoff.
- AC-24's command, runtime, test counts by layer, per-class coverage, and TEST-WEB source commit `369ab5a` must be recorded in the handoff.

Verification evidence:
- `mvn -q clean verify` (from `speed-backend/`) -> exit 0; 96 suites / 524 tests / 0 failures / 0 errors / 0 skipped; JaCoCo `jacoco:check` PASS.
- `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test` -> exit 0; 10 suites / 92 tests / 0 failures.
- `git hash-object` on the 7 imported TEST-WEB files -> all match baseline `369ab5a`; 4 controller files are additions-only after normalization.
- `git diff --stat 30d8e24 main -- speed-backend/src/main speed-backend/pom.xml` -> empty.
- Forbidden-pattern scan -> no `mockStatic`, `mockConstruction`, `Thread.sleep`, `@Commit`, `@Rollback`, `addFilters = false`, or `.with(user(` in the changed tests.
- `git status --short` -> only expected feature files; `application-test.yml` unchanged; no `target/` tracked.

Open questions:
- None blocking. The two major findings are test-quality defects with direct fixes; no production change is required.
