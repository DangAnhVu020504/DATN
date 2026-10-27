# Code review - TEST-NON-SERVICE - attempt 2

Verdict: APPROVE

Scope reviewed: `feature/TEST-NON-SERVICE` working tree at baseline `30d8e24` (all feature changes uncommitted), including the attempt-1 fix round. Re-reviewed the complete diff: `speed-backend/src/test/**`, `speed-backend/pom.xml`, `speed-backend/lombok.config`, `skill_agent/GEMINI.md`, and the spec/review trail. No file under `speed-backend/src/main/java` or `speed-backend/src/main/resources` changed.

Checks performed:
- AC traceability: mapped AC-1..AC-25 to code, tests and commands; AC-12 is now fully covered; AC-24 remains a handoff-stage item.
- Previous-review verification: re-read `code-review-1.md` and checked each finding against the current tree; both majors and both minors are fixed.
- Whole-file review: read every changed production/config/test-support/test file, `GEMINI.md`, `pom.xml`, `lombok.config`, and the spec/review history.
- DRY sweep: 7 TEST-WEB files are byte-identical to `369ab5a`; 4 controller files are additions-only (+21/+21/+19/+22, 0 deletions); no duplicate controller/filter suites. The small per-suite persistence helpers are unchanged from attempt 1 and remain local test setup, not shared production logic.
- Clean code: no dead production code, debug output, commented-out code, or test-only branches; the unused `OLD_TIMESTAMP` constant is gone.
- Correctness: re-checked entity defaults/callbacks with the new no-default fixtures, repository ordering after `entityManager.clear()`, pagination, controller status/body contracts, exception fail-fast paths, CORS/stateless behavior.
- Contract: checked request/response shapes, `ApiResponse` envelope, exception status/message mapping, DTO constraints/serialization, service delegation.
- Security: checked principal handling, JWT filter error paths, SecurityConfig path rules, CORS, CSRF, statelessness; no `addFilters = false` / `.with(user(...))`.
- Test design: layer-appropriate annotations, HP/ED/EX coverage, strict stubs, matchers/captors, isolation, AC-23 forbidden patterns, TC IDs with Vietnamese `@DisplayName`.
- Conventions: layering, reuse inventory, package placement, source-scope constraints.
- Gates: ran `mvn -q clean verify` and the targeted controller/filter command; ran static scans and diff checks.

Previous findings resolution:
- [major] Address default test was vacuous -> FIXED. `EntityFixtures.address(Customer)` builds without `.isDefault(...)` (`speed-backend/src/test/java/com/speed/delivery/support/EntityFixtures.java:69-71`); `TC-ENT-ADR-HP-01` uses it (`speed-backend/src/test/java/com/speed/delivery/entity/EntityDefaultsAndLifecycleTest.java:159-162`) and asserts `isFalse()` against the production default in `Address.java:53-54`; the explicit two-argument overload remains for the ED test.
- [major] OtpCode default test was vacuous -> FIXED. `EntityFixtures.otpCode(User, String)` builds without `.purpose(...)` (`EntityFixtures.java:162-164`); `TC-ENT-OTP-HP-01` uses it (`EntityDefaultsAndLifecycleTest.java:503-506`) and asserts `PASSWORD_RESET` against `OtpCode.java:31-32`; the three-argument overload remains for the ED test.
- [minor] Ordering tests lacked `entityManager.clear()` -> FIXED in all seven suites: `OrderRepositoryTest.java:270`, `OrderHistoryRepositoryTest.java:54`, `ReviewRepositoryTest.java:155`, `OtpCodeRepositoryTest.java:81`, `TransactionRepositoryTest.java:83`, `LogRepositoryTest.java:84`, `NotificationRepositoryTest.java:85`.
- [minor] Unused `OLD_TIMESTAMP` -> FIXED; no occurrence remains in `EntityFixtures` or the entity test.
- [note] `SecurityConfigTest` Mockito exception -> unchanged; approved spec §11.6.1; handoff note.
- [note] Request DTO 0/0 coverage -> confirmed; handoff note.
- [note] H2 limits -> unchanged; handoff note.

Findings:
- [note] `speed-backend/src/test/java/com/speed/delivery/config/SecurityConfigTest.java:22` - uses `MockitoExtension` and mocks while `GEMINI.md` describes config tests as direct JUnit/AssertJ. Spec §11.6.1 (`spec.md:837-842`) explicitly requires `authenticationManager(mockConfig)` and a mock `JwtAuthenticationFilter` constructor, so the code follows the approved spec. No code change; record the spec-level exception in the handoff.
- [note] `speed-backend/pom.xml:238-250` - the `com.speed.delivery.dto.request` PACKAGE rule has no executable lines in `jacoco.csv` after the Lombok-generated-code filter (0/0); the rule passes vacuously. AC-22 (`spec.md:315-317`) allows this when the handoff records the actual 0/0 result and the reason.
- [note] The 16 `@DataJpaTest` repository suites run on H2, not MySQL, and do not test isolation/concurrency; AC-11 (`spec.md:275-278`, `spec.md:727-735`) documents the limits. The handoff must repeat them.
- [note] Six out-of-scope service impls remain below 90% (`AuditLogServiceImpl` 35.5%, `FileStorageServiceImpl` 28.6%, `MapServiceImpl` 33.3%, `OTPServiceImpl` 4.3%, `EmailServiceImpl` 25.0%, `SMSServiceImpl` 50.0%). They are excluded from the 12-class gate by the approved scope, so this is not a regression. The handoff should identify them as out of scope so the JaCoCo report is not misread.
- [note] AC-24 is not yet provable: `docs/handoff/TEST-NON-SERVICE.md` does not exist. That artifact and its evidence are the next pipeline stage, not a code-review failure.

AC traceability:
- AC-1 -> `skill_agent/GEMINI.md:24,30-31,64-65,67-95,100-101` -> static `Select-String` checks (old phrases 0 results; new phrases present) + `mvn -q clean verify`; PASS.
- AC-2 -> `speed-backend/src/test/java/com/speed/delivery/controller/ControllerTestSupport.java:16`, `speed-backend/src/test/java/com/speed/delivery/security/JwtAuthenticationFilterTest.java:29` -> 7 `git hash-object` matches vs `369ab5a`; 4 controller files additions-only (+21/+21/+19/+22, 0 deletions); targeted `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test` 10 suites / 92 tests / exit 0; `git diff --stat 30d8e24 main -- speed-backend/src/main speed-backend/pom.xml` empty; PASS.
- AC-3 -> 9 controller suites -> 84 controller tests + 8 filter tests = 92; gap TCs `AD-TC12` (`AdminControllerTest.java:294`), `CU-TC07` (`CustomerControllerTest.java:176`), `DR-TC11` (`DriverControllerTest.java:223`), `OR-TC11` (`OrderControllerTest.java:311`) present and pass; PASS.
- AC-4 -> `ControllerTestSupport.java:29-32` + all controller tests -> `.principal(authentication())`, asserted `AUTH_EMAIL`, `shouldHaveNoInteractions`; static scan found no `addFilters = false` / `.with(user(...))`; PASS.
- AC-5 -> `JwtAuthenticationFilterTest.java:66-195` -> 8 tests `JWT-F-TC01..08`; `SecurityContextHolder` cleared in `@BeforeEach`/`@AfterEach`; PASS.
- AC-6 -> `UserRepositoryTest`, `RoleRepositoryTest`, `CustomerRepositoryTest`, `RefreshTokenRepositoryTest` -> the four named suites pass; 81 repository tests total across all 16 repository suites; duplicate-key cases pass; PASS.
- AC-7 -> `DriverRepositoryTest`, `AddressRepositoryTest`, `WalletRepositoryTest`, `TransactionRepositoryTest` -> ordering/filter tests pass; Address/Transaction `EX N/A` reasons in `spec.md:822`; PASS.
- AC-8 -> `OrderRepositoryTest`, `OrderHistoryRepositoryTest`, `PaymentRepositoryTest` -> revenue/boundary/no-row tests pass; OrderHistory `EX N/A` in `spec.md:822`; PASS.
- AC-9 -> `VoucherRepositoryTest`, `ReviewRepositoryTest` -> active-window/quota and average-null tests pass; PASS.
- AC-10 -> `NotificationRepositoryTest`, `OtpCodeRepositoryTest`, `LogRepositoryTest` -> newest-unused-purpose and count tests pass; `EX N/A` reasons in `spec.md:822`; PASS.
- AC-11 -> `spec.md:275-278`, `spec.md:727-735` -> documentation only; no production query changed; PASS.
- AC-12 -> `EntityDefaultsAndLifecycleTest.java:157-196,501-528` + no-default fixtures `EntityFixtures.java:69-75,162-168` + production defaults `Address.java:53-54`, `OtpCode.java:31-32` -> 32 entity TCs pass; PASS (both attempt-1 majors resolved).
- AC-13 -> `SecurityConfigTest.java:24` -> 4 tests; PASS.
- AC-14 -> `SecurityConfigWebTest.java:44` -> 16 tests; PASS.
- AC-15 -> `SwaggerConfigTest.java:17` -> 3 tests; PASS.
- AC-16 -> `DomainExceptionTest.java:11` -> 8 tests; PASS.
- AC-17 -> `GlobalExceptionHandlerTest.java:21` -> 10 tests; PASS.
- AC-18 -> `RequestValidationTest.java:18` -> 51 tests; PASS.
- AC-19 -> `RequestDeserializationTest.java:17` -> 6 tests; PASS.
- AC-20 -> `ResponseSerializationTest.java:17`, `ApiResponseTest.java:15` -> 20 tests (14 + 6); PASS. (The attempt-1 report's "17" count was a transcription error; the suite is complete per §11.6.8-§11.6.9.)
- AC-21 -> `speed-backend/pom.xml:158-268`, `lombok.config` -> 12-service CLASS rule retained; new CLASS rule for controller/filter/config/handler/entity/exception/`ApiResponse`; two PACKAGE rules for dto.request/dto.response; no BUNDLE DTO rule; `jacoco:check` ran in `verify` and passed; PASS.
- AC-22 -> `mvn -q clean verify` + `target/site/jacoco/jacoco.csv` -> 524 tests / exit 0; 12 in-scope services 93.3%-100% (Order 94.9%, Review 93.3%, Customer 96.1%, the rest 100%); gated non-service classes 100% (controller 116/116, filter 18/18, config 41/41, entity 56/56, exception 52/52, response DTO 23/23); request DTO 0/0 with AC-22 allowance; PASS.
- AC-23 -> all changed test files + static scan -> 0 hits for `@SpringBootTest`, `mockStatic`, `mockConstruction`, `Thread.sleep`, `@Commit`, `@Rollback`, `addFilters = false`, `.with(user(`, `@MockBean`, `@DirtiesContext`, `@Disabled`; TC IDs + Vietnamese `@DisplayName`; PASS.
- AC-24 -> gate/coverage data available; `docs/handoff/TEST-NON-SERVICE.md` does not exist yet -> PENDING at the handoff stage; not a code-review failure.
- AC-25 -> `git status --porcelain`, `git diff --name-only 30d8e24`, production range diff -> no `speed-backend/src/main/java` or `src/main/resources` changes; no `target/` tracked; PASS.

Deferred minor findings (must appear in the handoff document):
- None from this code review. The two attempt-1 minor findings are fixed and verified.

Handoff notes (non-findings):
- `SecurityConfigTest` uses Mockito because approved spec §11.6.1 requires `authenticationManager(mockConfig)` and a mock filter constructor, despite the general GEMINI config-test wording.
- The request DTO package is absent from `jacoco.csv` after Lombok filtering (0/0); AC-22 permits the passing zero-total rule when the handoff records it.
- AC-11's H2-versus-MySQL and no-concurrency limits must be repeated in the handoff.
- AC-24's command, runtime, test counts by layer, per-class coverage, and TEST-WEB source commit `369ab5a` must be recorded in the handoff.
- The six out-of-scope service impls below 90% must be identified as out of scope in the handoff so the 12-service gate is not misread.
- Spec-review-2 left three deferred minor text findings (`spec-review-2.md:41-43`); they have no residual code impact, but the handoff must list them under "Known limitations".

Verification evidence:
- `mvn -q clean verify` (from `speed-backend/`) -> exit 0; 96 suites / 524 tests / 0 failures / 0 errors / 0 skipped; JaCoCo `jacoco:check` PASS. The full-gate reports were produced at 2026-10-27 13:41-13:43, newer than the newest source file (2026-10-26 16:57); the targeted rerun below only refreshed the 10 controller/filter reports.
- `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test` -> exit 0; 10 suites / 92 tests / 0 failures (rerun after the fix round).
- `git hash-object` on the 7 imported TEST-WEB files -> all match `369ab5a`.
- `git archive 369ab5a ...` + `git diff --no-index --numstat` -> +21/0, +21/0, +19/0, +22/0 for the four gap-TC files.
- `git diff --stat 30d8e24 main -- speed-backend/src/main speed-backend/pom.xml` -> empty; `git status` shows only the expected feature files and no `target/`.
- Forbidden-pattern scan -> 0 hits for all AC-23 patterns.
- `jacoco.csv` parse -> 12 in-scope services >=90%; all gated non-service classes 100%; request DTO 0/0.

Open questions:
- None blocking. The only pending item is the handoff document (AC-24), which is the next pipeline stage.
