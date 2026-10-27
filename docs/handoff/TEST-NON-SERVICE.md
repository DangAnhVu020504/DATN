# TEST-NON-SERVICE - Handoff

## 1. Summary
Feature mở rộng kiểm thử ra ngoài tầng service: 9 controller + 4 TC gap (import 11 file TEST-WEB tại `369ab5a`), `JwtAuthenticationFilter`, 16 repository, 16 entity, `SecurityConfig`/`SwaggerConfig`, 6 exception + `GlobalExceptionHandler`, 8 request DTO và 14 response DTO. `mvn -q clean verify` pass với 96 file Surefire XML / 524 test / 0 failure; 12 service impl giữ ≥90% line; không đổi mã production. Branch `feature/TEST-NON-SERVICE`, thay đổi chưa commit.

## 2. Why
- Trước feature, controller/entity/repository/config/exception/DTO gần như 0% line, handler chỉ 5,3% nhờ context demo, nên lỗi HTTP contract, ánh xạ JPA, validation và security rule không bị bắt sớm (spec §1.1).
- Quyết định: mở rộng theo spec đã duyệt, mỗi tầng dùng kỹ thuật phù hợp; TEST-WEB được tiếp nhận (superseded/absorbed), không merge riêng.
- Loại bỏ: merge TEST-WEB thành feature riêng (hai nguồn sự thật); `@WebMvcTest` cho controller (cần context, chậm); MySQL/Testcontainers (ngoài phạm vi, H2 có sẵn); thêm dependency Maven; sửa production để test dễ hơn (FR-12).

## 3. What changed
- `speed-backend/src/test/java/com/speed/delivery/controller/` -> 9 suite (84 TC) + `ControllerTestSupport`; 4 TC gap `AD-TC12`, `CU-TC07`, `DR-TC11`, `OR-TC11`.
- `speed-backend/src/test/java/com/speed/delivery/security/JwtAuthenticationFilterTest.java` -> 8 TC, import nguyên từ `369ab5a`.
- `speed-backend/src/test/java/com/speed/delivery/repository/` -> 16 `*RepositoryTest`, 81 TC.
- `speed-backend/src/test/java/com/speed/delivery/entity/EntityDefaultsAndLifecycleTest.java` -> 32 TC.
- `speed-backend/src/test/java/com/speed/delivery/config/` -> `SecurityConfigTest` (4), `SecurityConfigWebTest` (16), `SwaggerConfigTest` (3).
- `speed-backend/src/test/java/com/speed/delivery/exception/` -> `DomainExceptionTest` (8), `GlobalExceptionHandlerTest` (10).
- `speed-backend/src/test/java/com/speed/delivery/dto/request/` -> `RequestValidationTest` (51), `RequestDeserializationTest` (6).
- `speed-backend/src/test/java/com/speed/delivery/dto/response/` -> `ResponseSerializationTest` (14), `ApiResponseTest` (6).
- `speed-backend/src/test/java/com/speed/delivery/support/` -> `EntityFixtures`, `TestObjectMapper`.
- `speed-backend/pom.xml` -> thêm rule JaCoCo CLASS 90% cho controller/filter/config/handler/entity/exception/`ApiResponse` và hai rule PACKAGE cho DTO; giữ rule 12 service (`pom.xml:158-268`).
- `speed-backend/lombok.config` -> `config.stopBubbling` + `lombok.addLombokGeneratedAnnotation` (2 dòng) để JaCoCo bỏ code Lombok sinh.
- `skill_agent/GEMINI.md` -> hợp đồng kiểm thử nhiều tầng, gate `mvn -q clean verify`, ghi nhận TEST-WEB; `specs/TEST-NON-SERVICE/` + `docs/handoff/TEST-NON-SERVICE.md` -> spec/review/handoff.
- Không file nào dưới `speed-backend/src/main/java` hoặc `src/main/resources` thay đổi.

## 4. How it works
- Controller: `ControllerTestSupport.mockMvcFor` dựng `MockMvcBuilders.standaloneSetup` với `GlobalExceptionHandler` và `PageableHandlerMethodArgumentResolver` (`ControllerTestSupport.java:22-27`); `authentication()` trả principal `AUTH_EMAIL` + `ROLE_CUSTOMER` (`ControllerTestSupport.java:29-32`). Suite dùng `@Mock` service, `@InjectMocks` controller, `.principal(authentication())`; assert status/message/envelope và delegation.
- Filter: `JwtAuthenticationFilterTest` mock `JwtTokenProvider`, `CustomUserDetailsService`, `FilterChain`, dùng `MockHttpServletRequest`/`Response` thật; clear `SecurityContextHolder` trong `@BeforeEach`/`@AfterEach`.
- Repository: 16 suite `@DataJpaTest` + `@AutoConfigureTestDatabase(replace = NONE)` + `@ActiveProfiles("test")`; `saveAndFlush` cho unique constraint; backdate timestamp bằng `JdbcTemplate` rồi `entityManager.clear()` trước khi query (AC-11).
- Entity: test cùng package `com.speed.delivery.entity` gọi trực tiếp callback protected `onCreate`/`onUpdate`; `EntityFixtures.address(Customer)` và `otpCode(User,String)` bỏ field default để assert default thật, không phải giá trị fixture.
- Config/exception/DTO: `SecurityConfigTest` kiểm bean (BCrypt, CORS, `AuthenticationManager`); `SecurityConfigWebTest` là MVC slice với `@WebMvcTest` + `@Import(SecurityConfig, JwtAuthenticationFilter, ProbeController)` + `@MockitoBean`; `SwaggerConfigTest`, `DomainExceptionTest`, `GlobalExceptionHandlerTest` gọi trực tiếp; DTO dùng Jakarta `Validator` và `TestObjectMapper` (`JavaTimeModule`, tắt `WRITE_DATES_AS_TIMESTAMPS`).
- JaCoCo: `lombok.addLombokGeneratedAnnotation` loại getter/builder/equals khỏi phép đo; rule chỉ gate LINE, repository interface không có executable line nên không gate.

## 5. Contracts
- Không đổi API production. 54 endpoint của 9 controller được khóa bởi test: method/path, status, `$.success`, `$.message`, field `$.data` và delegation (bảng §7.5).
- Envelope `ApiResponse<T>`: `success`, `message`, `data`, `errors`, `timestamp`; `data`/`errors` null bị bỏ khỏi JSON (`@JsonInclude(NON_NULL)`), `timestamp` serialize ISO string.
- Exception -> HTTP: `ResourceNotFoundException` 404, `DuplicateResourceException` 409, `BadRequestException` 400, `UnauthorizedException` 401, `BadCredentialsException` 401, `AccessDeniedException` 403, `PaymentFailedException` 402, `VoucherExpiredException` 400, validation 400 + `errors`, còn lại 500.
- Security: `/auth/**` và swagger public, `OPTIONS` public; `/admin/**` `ROLE_ADMIN`, `/drivers/**` `ROLE_DRIVER`, `/customers/**` `ROLE_CUSTOMER`, còn lại authenticated; CSRF tắt; session `STATELESS`; CORS đọc `app.cors.allowed-origins`.
- Filter: chỉ nhận tiền tố chính xác `"Bearer "`; token lỗi/provider/userDetails ném lỗi thì không set auth và chain vẫn chạy đúng một lần (fail-open). Không có event/message queue.

## 6. Configuration and migration
- Không có env var mới, migration DB, feature flag hay thứ tự rollout; thay đổi chỉ ở test/build.
- Cần JDK 21 + Maven 3.9+; `mvnw.cmd` trong checkout này hỏng, dùng Maven hệ thống.
- `src/test/resources/application-test.yml` không đổi: H2 `jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1`, `ddl-auto: create-drop`, `app.cors.allowed-origins: http://localhost:5173`, JWT secret test-only. H2 nhận `columnDefinition = "TEXT"` nên không cần `MODE=MySQL` (spec-review-2 note).
- `speed-backend/lombok.config` và rule JaCoCo trong `pom.xml` là một phần của gate; xóa chúng sẽ làm sai số coverage/gate, không phải cấu hình runtime.

## 7. How to verify

### 7.1 Gate (chạy trong phiên này)
Từ `speed-backend/`: `mvn -q clean verify` -> exit 0; `jacoco:check` gắn ở phase `verify` PASS (chạy lại trực tiếp `mvn -q jacoco:check@check` cũng exit 0). Tổng hợp Surefire: **96 file XML, 524 test, 0 failure, 0 error, 0 skipped**; tổng thuộc tính `time` = **52.145 s**.

### 7.2 Controller + filter
Từ `speed-backend/`: `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test` -> exit 0; 10 file XML / **92 test** / 0 failure / 0 error / 0 skipped.

### 7.3 Số test theo tầng
| Tầng | Lớp test | Test |
|---|---|---|
| Unit Mockito (12 service impl) | 12 | 180 |
| Unit Mockito (`JwtAuthenticationFilterTest`) | 1 | 8 |
| Standalone MVC (9 controller) | 9 | 84 |
| MVC slice (`SecurityConfigWebTest`) | 1 | 16 |
| JPA slice (16 repository) | 16 | 81 |
| Direct JUnit (config 2, exception 2, DTO 4, entity 1) | 9 | 134 |
| Test cũ/demo ngoài phạm vi mới (`JwtTokenProvider`, `CustomUserDetailsService`, `SpeedApplication`, `demo/`) | 5 | 21 |
| **Tổng** | **53** | **524** |

`SecurityConfigTest` nằm ở nhóm direct JUnit nhưng dùng Mockito theo yêu cầu spec §11.6.1 (xem §8).

### 7.4 Coverage từ `target/site/jacoco/jacoco.csv` (full gate)
12 service impl được gate (LINE; branch ghi tham khảo):

| Lớp | Line | Branch |
|---|---|---|
| AuthServiceImpl | 155/155 (100%) | 25/32 (78,1%) |
| OrderServiceImpl | 203/214 (94,9%) | 31/66 (47,0%) |
| PaymentServiceImpl | 28/28 (100%) | 8/8 |
| PricingServiceImpl | 19/19 (100%) | 4/4 |
| VoucherServiceImpl | 37/37 (100%) | 19/20 (95,0%) |
| WalletServiceImpl | 71/71 (100%) | 12/12 |
| DriverServiceImpl | 59/59 (100%) | 9/10 (90,0%) |
| CustomerServiceImpl | 98/102 (96,1%) | 21/30 (70,0%) |
| AdminServiceImpl | 49/49 (100%) | 5/6 (83,3%) |
| NotificationServiceImpl | 46/46 (100%) | 0/0 |
| ReviewServiceImpl | 42/45 (93,3%) | 12/14 (85,7%) |
| DistanceServiceImpl | 12/12 (100%) | 0/0 |

Lớp gate ngoài service (tất cả 100% line): controller `AdminController 10/10, AuthController 19/19, CustomerController 6/6, DriverController 10/10, NotificationController 10/10, OrderController 11/11, ReviewController 5/5, VoucherController 42/42, WalletController 3/3` (tổng 116/116, branch 8/8); `JwtAuthenticationFilter` 18/18 (branch 8/8); `SecurityConfig` 26/26; `SwaggerConfig` 15/15; `GlobalExceptionHandler` 38/38; exception `BadRequest 2/2, Duplicate 2/2, ResourceNotFound 4/4, Unauthorized 2/2, VoucherExpired 2/2, PaymentFailed 2/2` (tổng 14/14); entity `Address 5/5, Customer 5/5, Driver 5/5, Log 2/2, Notification 2/2, Order 5/5, OrderHistory 2/2, OtpCode 2/2, Payment 5/5, RefreshToken 2/2, Review 2/2, Role 2/2, Transaction 2/2, User 5/5, Voucher 5/5, Wallet 5/5` (tổng 56/56); `ApiResponse` 23/23.

PACKAGE DTO: `com.speed.delivery.dto.response` 23/23 line (chỉ `ApiResponse` còn dòng thực thi); `com.speed.delivery.dto.request` **0/0** (không có dòng thực thi sau Lombok filter; rule pass vacuous, AC-22 cho phép).

### 7.5 Endpoint -> HP test (54 endpoint / 9 controller)
- Auth (9): POST `/auth/register`=AU-TC01; POST `/auth/login`=AU-TC02; POST `/auth/refresh`=AU-TC03; POST `/auth/forgot-password`=AU-TC04; POST `/auth/reset-password`=AU-TC05; PUT `/auth/change-password`=AU-TC06; POST `/auth/logout`=AU-TC07; GET `/auth/profile`=AU-TC08; PUT `/auth/profile`=AU-TC09.
- Admin (8): GET `/admin/dashboard`=AD-TC01; GET `/admin/users`=AD-TC02 (ED AD-TC12); GET `/admin/users/{id}`=AD-TC03; PUT `/admin/users/{id}/toggle-active`=AD-TC04/AD-TC05; DELETE `/admin/users/{id}`=AD-TC06; GET `/admin/logs`=AD-TC07; GET `/admin/logs/user/{userId}`=AD-TC08; GET `/admin/orders`=AD-TC09.
- Customer (4): GET `/customers/{id}/addresses`=CU-TC01; POST `/customers/{id}/addresses`=CU-TC02; PUT `/customers/{id}/addresses/{addressId}`=CU-TC03; DELETE `/customers/{id}/addresses/{addressId}`=CU-TC04.
- Driver (8): PUT `/drivers/{id}/availability`=DR-TC01/DR-TC02; POST `/drivers/{id}/orders/{orderId}/accept`=DR-TC03; POST `/drivers/{id}/orders/{orderId}/reject`=DR-TC04; PUT `/drivers/{id}/orders/{orderId}/complete`=DR-TC05; GET `/drivers/{id}/orders`=DR-TC06 (ED DR-TC11); GET `/drivers/{id}/available-orders`=DR-TC07; GET `/drivers/{id}/earnings`=DR-TC08; GET `/drivers/{id}`=DR-TC09.
- Notification (6): GET `/notifications/user/{userId}`=NO-TC01; PUT `/notifications/{id}/read`=NO-TC02; DELETE `/notifications/{id}`=NO-TC03; GET `/notifications/user/{userId}/unread-count`=NO-TC04; POST `/notifications`=NO-TC05; POST `/notifications/order`=NO-TC06.
- Order (7): POST `/orders`=OR-TC01; GET `/orders/{id}`=OR-TC02; GET `/orders/{id}/history`=OR-TC03; GET `/orders/code/{orderCode}`=OR-TC04; GET `/orders/customer/{customerId}`=OR-TC05; PUT `/orders/{id}/status`=OR-TC06 (EX OR-TC11); PUT `/orders/{id}/cancel`=OR-TC07.
- Review (3): POST `/reviews`=RE-TC01; GET `/reviews/order/{orderId}`=RE-TC02; GET `/reviews/driver/{driverId}`=RE-TC03.
- Voucher (6): GET `/vouchers/active`=VO-TC01; GET `/vouchers`=VO-TC02; PUT `/vouchers/{id}/toggle`=VO-TC03; GET `/vouchers/{id}`=VO-TC04; POST `/vouchers/validate`=VO-TC05; POST `/vouchers`=VO-TC06.
- Wallet (3): GET `/wallets/driver/{driverId}`=WA-TC01; GET `/wallets/driver/{driverId}/transactions`=WA-TC02; POST `/wallets/driver/{driverId}/withdraw`=WA-TC03.

### 7.6 AC-24 evidence
| Yêu cầu AC-24 | Bằng chứng trong phiên này |
|---|---|
| Gate command | `mvn -q clean verify` từ `speed-backend/` -> exit 0; `jacoco:check` PASS |
| Tổng test | 96 file Surefire XML: 524 test / 0 failure / 0 error / 0 skipped |
| Thời gian | tổng `time` trong Surefire XML = 52.145 s |
| Theo tầng | bảng §7.3 |
| Coverage lớp gate | bảng §7.4; 12 service 93,3-100% line |
| Endpoint -> HP | §7.5, đủ 54 endpoint |
| TEST-WEB | tip `369ab5ad8a7eb36ce6ec5b2b81dc85dba1e861a1` (`369ab5a`); 7 file hash-object khớp byte-for-byte, 4 file thêm đúng 1 gap TC |
| Production | `git diff --name-only 30d8e24 -- speed-backend/src/main` rỗng; `main` = `30d8e24` |
| `target/` | `git status --porcelain` không có `target/` |
| AC-24 | bằng chứng nằm trong tài liệu này |

Không copy output thô vào `bang_chung_so_lieu/` trong phiên này, nên không có đường dẫn bằng chứng ở đó.

## 8. Known limitations
- `SecurityConfigTest` dùng Mockito dù `GEMINI.md` mô tả config test là direct JUnit/AssertJ; spec §11.6.1 yêu cầu `authenticationManager(mockConfig)` và mock filter constructor. Spec-level exception, không cần sửa code (code-review-2 note). Owner: unassigned.
- Rule PACKAGE `com.speed.delivery.dto.request` là **0/0** sau Lombok filter; rule pass vacuous, được AC-22 cho phép, chỉ là guard chống hồi quy chứ không chứng minh logic DTO. Owner: unassigned.
- Repository test chạy H2, không phải MySQL; không test isolation/concurrency, dialect/collation, transaction locking hay `TEXT` đặc thù MySQL; không thay thế integration test MySQL/Testcontainers (AC-11, spec §11.4). Feature không sửa production query. Owner: unassigned.
- Sáu service impl ngoài gate 12 lớp vẫn dưới 90% line và không thuộc phạm vi feature: `AuditLogServiceImpl` 35,5%, `FileStorageServiceImpl` 28,6%, `MapServiceImpl` 33,3%, `OTPServiceImpl` 4,3%, `EmailServiceImpl` 25,0%, `SMSServiceImpl` 50,0% (code-review-2 note). Owner: unassigned.
- AC-24 chỉ provable sau khi tài liệu này tồn tại; bằng chứng đã ghi ở §7. Owner: unassigned.
- Ba minor text của spec-review-2 chưa sửa spec (không ảnh hưởng code): block thay thế §11.8 thiếu hai tên package DTO dù `GEMINI.md` đã có; quy tắc "mỗi TC một constraint" mơ hồ với blank vi phạm thêm `@Size`/`@Pattern`; hướng dẫn `onCreate` chung nói set cả hai timestamp trong khi 8 entity chỉ có `createdAt`. Owner: unassigned.
- Characterization các điểm yếu hợp đồng hiện có, không sửa: request chưa auth tới endpoint bảo vệ trả 403 thay vì 401; `discountType`/query param sai kiểu rơi vào handler generic (500); `NotificationController.sendNotification` không validate title/message rỗng. Owner: unassigned.
- Assumptions của spec §12.1 (owner: unassigned): TEST-WEB (tip `369ab5a`) bị absorbed và không merge riêng; production không đổi giữa `30d8e24` và `main` (kiểm lại phiên này: rỗng); H2 đại diện chấp nhận được cho MySQL ở tầng repository/entity; 90% line là ngưỡng chuẩn, không hạ gate service; `lombok.config` là thay đổi build/test hợp lệ; `@MockitoBean` có sẵn, `@MockBean` không dùng; `@WebMvcTest` cần `@Import(ProbeController.class)`; test cũ và `demo/` giữ nguyên; frontend ngoài phạm vi; mục tiêu ≤5 phút (số đo test 52.145 s); `EX N/A` theo bảng §11.6; nếu `main` tiến thêm trước khi commit phải chạy lại kiểm tra production diff.
- Không còn deferred minor từ code-review-2; hai minor của code-review-1 (`entityManager.clear()`, `OLD_TIMESTAMP`) đã fix và được xác nhận.

## 9. Rollback
Feature chưa commit; rollback bằng cách hoàn nguyên hai file đã sửa và xóa các file/directory mới:
```
git checkout -- speed-backend/pom.xml skill_agent/GEMINI.md
Remove-Item -Recurse -Force speed-backend/src/test/java/com/speed/delivery/config, speed-backend/src/test/java/com/speed/delivery/controller, speed-backend/src/test/java/com/speed/delivery/dto, speed-backend/src/test/java/com/speed/delivery/entity, speed-backend/src/test/java/com/speed/delivery/exception, speed-backend/src/test/java/com/speed/delivery/repository, speed-backend/src/test/java/com/speed/delivery/support
Remove-Item speed-backend/src/test/java/com/speed/delivery/security/JwtAuthenticationFilterTest.java, speed-backend/lombok.config
```
Nếu đã commit, `git revert <commit>` là đủ. Không có migration DB, dữ liệu hay cấu hình production cần đảo ngược.

## 10. Follow-ups
- Thêm `AuthenticationEntryPoint` để request chưa auth trả 401 thay vì 403 (spec §12.2); hiện chỉ characterization.
- Validate `discountType` và query param bắt buộc ở controller để trả 400 thay vì 500; thêm validation title/message cho `NotificationController` (feature riêng, ngoài FR-12).
- Cân nhắc Testcontainers MySQL cho repository để phủ dialect/isolation/concurrency; hiện H2 là giới hạn đã ghi.
- Bổ sung test/gate cho 6 service impl ngoài phạm vi nếu muốn nâng coverage toàn hệ thống.
- Sửa ba minor text của spec-review-2 trong một thay đổi docs-only; không gộp vào feature này.
- Nếu cần trích dẫn số liệu thô trong luận văn, copy output vào `bang_chung_so_lieu/` bằng một evidence commit riêng (GEMINI.md §6), không đưa vào feature commit.
