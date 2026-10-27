# Spec review - TEST-NON-SERVICE - attempt 2

Verdict: APPROVE

## Checks performed

- Re-read `specs/TEST-NON-SERVICE/spec.md` end-to-end (test strategy, matrices, AC-1..AC-25, §11.8 GEMINI update).
- Re-read `specs/TEST-NON-SERVICE/reviews/spec-review-1.md` and checked every previous finding against the revised spec and the current tree.
- Re-read `skill_agent/GEMINI.md` and compared the required update with AC-1.
- Verified `feature/TEST-WEB` at `369ab5a`: 11 reusable files, 88 tests (80 controller + 8 filter), and an empty production/pom diff against `30d8e24`.
- Verified controller signatures and the four gap scenarios (`AD-TC12`, `CU-TC07`, `DR-TC11`, `OR-TC11`) against the actual controllers.
- Verified all 16 repositories, 16 entities, 8 request DTOs, 14 response DTOs, 6 exceptions plus `GlobalExceptionHandler`, `SecurityConfig`, `SwaggerConfig`, and `JwtAuthenticationFilter`.
- Ran temporary probes in a detached worktree, then removed the worktree:
  - `OrderRepoProbeTest`: `calculateRevenueAfter` with `o.status = 'DELIVERED'` executes successfully on H2/Hibernate 6.6.
  - `SecurityConfigWebProbeTest`: 5 tests pass; nested `ProbeController` + `@Import`, `/auth/**`, `/admin/**`, `/drivers/**`, swagger paths, `@MockitoBean`, valid Bearer token, and `getSession(false) == null`.
- Inspected JaCoCo 0.8.12 bytecode (`BundleChecker`, `Rule`, `Limit`): CLASS rules use qualified class names, PACKAGE rules use dotted package names, and a zero-total counter produces a passing `NaN` ratio.
- Confirmed probe cleanup: `git status --short` shows only `?? specs/`.

## Previous findings resolution

| Prior finding | Status | Evidence in revised spec |
|---|---|---|
| Blocker: `addFilters = false` + `user()` => null `Authentication` | Resolved | AC-4 (`spec.md:252-256`), §11.2 (`spec.md:660`), standalone MVC + `.principal(...)` |
| Blocker: nested `ProbeController` not registered without `@Import` | Resolved | §11.6.2 (`spec.md:850-864`); probe passed with `@Import` |
| Blocker: `EX N/A` contradicted GEMINI | Resolved | §11.6 (`spec.md:817-829`); GEMINI replacement (`spec.md:1174-1178`) |
| Blocker: no unauthenticated `/orders/probe` case | Resolved | `TC-CFG-WEB-ED-05` (`spec.md:890`) |
| Major: AC-1 only checked one old sentence | Resolved | AC-1 checks both old sentences and the new text (`spec.md:226-240`) |
| Major: exception/DTO claimed as pure Mockito | Resolved | Direct JUnit rules (`spec.md:1156-1158`, `spec.md:1169-1171`) |
| Major: swagger endpoints not covered | Resolved | `TC-CFG-WEB-HP-02..04` (`spec.md:877-879`) |
| Major: `VoucherExpired`/`PaymentFailed` combined | Resolved | `TC-EXC-DOM-HP-06/07` (`spec.md:912-913`) |
| Major: DTO gate used BUNDLE | Resolved | Two PACKAGE rules (`spec.md:1062`, `spec.md:1076`, `spec.md:1092-1095`) |
| Major: gate still `mvn -q verify` | Resolved | AC-1/AC-22 and §11.9 use `mvn -q clean verify` (`spec.md:236-237`, `spec.md:315`, `spec.md:1191`) |
| Minor: `@DataJpaTest` datasource replacement | Resolved | `Replace.NONE` + test profile (`spec.md:722`, `spec.md:1167-1168`) |
| Minor: STATELESS not tested | Resolved | `TC-CFG-WEB-HP-10` (`spec.md:885`); probe confirmed no session |
| Minor: `LoginRequest` blank ambiguity | Resolved | Separate EDs (`spec.md:945`); AC-18 (`spec.md:301-303`) |
| Note: §11.8 title said "follow-up" | Resolved | Title now "Cập nhật hợp đồng `GEMINI.md` trong feature này" (`spec.md:1122`) |
| Open question: TEST-WEB duplicate FQCN | Resolved | TEST-WEB absorbed; no duplicate suites (`spec.md:1232-1234`) |

## Findings

- [minor] `specs/TEST-NON-SERVICE/spec.md:238-239` vs `spec.md:1149-1183` - AC-1 requires `com.speed.delivery.dto.request` and `com.speed.delivery.dto.response` to exist in `GEMINI.md`, but the prescribed replacement block only says "DTO packages are gated by JaCoCo `PACKAGE` rules" without the two dotted names. A developer following the block verbatim would miss AC-1. Fix: add both dotted package names to the DTO bullet in the replacement block, or state explicitly that they must be inserted during the GEMINI edit.
- [minor] `specs/TEST-NON-SERVICE/spec.md:937-949` - The rule "mỗi TC kiểm tra một constraint" is ambiguous for blank values that also violate a second constraint (`ChangePasswordRequest.newPassword` blank also violates `@Size`; `RegisterRequest.password`/`fullName` blank also violate `@Size`; `RegisterRequest.phone` blank also violates `@Pattern`). Fix: state that these TCs assert the intended property/message (or the presence of the target violation), not that the violation set has exactly one element.
- [minor] `specs/TEST-NON-SERVICE/spec.md:807-813` - The generic `onCreate` instruction says to set both `createdAt` and `updatedAt`, but six entities (`OrderHistory`, `Transaction`, `Review`, `Notification`, `OtpCode`, `RefreshToken`, `Role`, `Log`) have only `createdAt`. Fix: make the instruction per entity/callback shape.
- [note] `specs/TEST-NON-SERVICE/spec.md:766-768` - The JPQL literal `o.status = 'DELIVERED'` is valid under the current Hibernate 6.6/H2 stack; the probe passed, so AC-8 is implementable without changing the production query.
- [note] `specs/TEST-NON-SERVICE/spec.md:871-872` - `server.servlet.context-path: /api` from `application-test.yml` is not applied to `MockMvc` in the probe; `/auth/ping` worked without a prefix. The conditional `.contextPath("/api")` hedge is harmless.
- [note] `specs/TEST-NON-SERVICE/spec.md:852-867` - `@WebMvcTest(controllers = ProbeController.class)` together with `@Import(ProbeController.class)` did not create a duplicate mapping; the 5-test probe passed.
- [note] `specs/TEST-NON-SERVICE/spec.md:1050-1098` - JaCoCo CLASS/PACKAGE matching was verified against the 0.8.12 `BundleChecker`; the zero-total PACKAGE case passes because `Limit.check` returns no violation for `NaN`, as the spec documents.
- [note] `specs/TEST-NON-SERVICE/spec.md:722-742` - H2 accepted the entity `TEXT` columns in the probe (`Order` insert and full DDL); the conditional `MODE=MySQL` fallback was not needed.

## Open questions

None blocking.
