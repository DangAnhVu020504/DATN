# TEST-NON-SERVICE - Mở rộng kiểm thử ra ngoài tầng service

## 1. Problem and goal

### 1.1 Hiện trạng

Đề tài hiện chỉ kiểm thử tầng service bằng Mockito thuần. Các lớp còn lại của backend
(`controller/`, `repository/`, `entity/`, `config/`, `exception/`, `dto/`, bộ lọc JWT) chưa có
test riêng. Báo cáo độ phủ `Do_bao_phu_he_thong_chi_tiet_lop.csv` cho thấy:

- 9 controller, `ApiResponse`, `JwtAuthenticationFilter` và phần lớn entity ở 0% line coverage.
- `GlobalExceptionHandler` chỉ đạt 5,3% line coverage (chỉ nhờ context demo).
- Các repository interface không có test hành vi; các query dẫn xuất/JPQL chưa từng được thực thi
  trong môi trường test.

Vì vậy, các lỗi ở tầng HTTP contract, ánh xạ JPA, ràng buộc dữ liệu, validation DTO, cấu hình bảo
mật và exception mapping không được phát hiện sớm.

### 1.2 Mục tiêu

Bổ sung một tầng kiểm thử có kỷ luật cho toàn bộ các package ngoài service, với kỹ thuật phù hợp
từng lớp:

- Controller: **tái sử dụng nguyên 9 suite + `ControllerTestSupport` từ `feature/TEST-WEB`**
  (tip `369ab5a`), dùng `MockMvcBuilders.standaloneSetup` và `.principal(...)`, không dùng
  `@WebMvcTest`, không dùng `addFilters = false` với `user()`.
- `JwtAuthenticationFilter`: **tái sử dụng nguyên `JwtAuthenticationFilterTest` từ TEST-WEB**
  (Mockito thuần).
- Repository và entity: `@DataJpaTest` + H2, dùng repository/entity thật, kiểm tra query, ràng buộc
  và callback vòng đời.
- Config, exception, DTO: JUnit 5 trực tiếp, không cần Spring context; DTO dùng Jakarta Validator
  và Jackson `ObjectMapper`; security rule dùng một `@WebMvcTest` có probe controller.
- Bốn test gap được bổ sung vào các suite controller đã import để mỗi suite có đủ HP/ED/EX.

Kết quả phải giữ nguyên hành vi production, không làm giảm gate 90% line coverage hiện có của 12
service impl, và bổ sung gate cho các lớp ngoài service có logic thực thi.

### 1.3 Quyết định mở rộng phạm vi và tiếp nhận TEST-WEB

`GEMINI.md` hiện ghi:

> The thesis experiment lives at the service layer only. Controllers, entities and repositories
> are not unit-test targets here.

Con người đã **phê duyệt rõ ràng** việc mở rộng phạm vi kiểm thử ra ngoài tầng service cho feature
này:

- Spec này là nguồn sự thật cho phạm vi mới.
- `GEMINI.md` **phải** được cập nhật trong cùng feature (FR-1, AC-1) để hợp đồng dự án không còn
  mâu thuẫn.
- Việc mở rộng chỉ áp dụng cho backend, cho các package được liệt kê trong §3.1. Frontend vẫn nằm
  ngoài phạm vi.
- Kết quả thực nghiệm Mocking (so sánh có/không Mock) vẫn chỉ lấy từ các suite Mockito thuần và
  hai test demo hiện có; số liệu slice/standalone test không được trộn vào kết quả thực nghiệm đó.

**TEST-WEB bị TEST-NON-SERVICE tiếp nhận (superseded/absorbed):**

- `feature/TEST-WEB` (tip `369ab5a`) đã có 9 controller test, `ControllerTestSupport` và
  `JwtAuthenticationFilterTest`; 88 test, 100% line trên 10 SUT.
- TEST-NON-SERVICE **import đúng 11 file đó** làm điểm xuất phát cho controller và filter. Không
  tạo suite controller/filter trùng tên hoặc trùng hành vi.
- Bốn TC gap được thêm vào 4 file controller đã import: `AD-TC12`, `CU-TC07`, `DR-TC11`,
  `OR-TC11`. Các TC gốc của TEST-WEB giữ nguyên id và nội dung.
- `specs/TEST-WEB/`, review TEST-WEB và `docs/handoff/TEST-WEB.md` chỉ là lịch sử; không sửa, không
  xóa, không import vào feature này. TEST-WEB không được merge riêng.

### 1.4 Định nghĩa tầng kiểm thử dùng trong spec

| Tầng | Định nghĩa | Công cụ | Có tính là "unit test" của thực nghiệm Mocking? |
|---|---|---|---|
| Unit thuần (Mockito) | Không Spring context, không DB, không mạng; mock mọi dependency ở biên | JUnit 5, Mockito, AssertJ | Có; chỉ 12 service impl và `JwtAuthenticationFilter` |
| Standalone MVC | Không Spring context; controller thật, handler thật, validator thật, service mock | `MockMvcBuilders.standaloneSetup`, `MockMvc`, `@Mock` | Không; báo cáo riêng |
| MVC slice | Spring MVC context tối thiểu, security filter chain thật | `@WebMvcTest`, `@Import`, `@MockitoBean` | Không; báo cáo riêng |
| JPA slice | Spring Data JPA + H2 in-memory, repository/entity thật | `@DataJpaTest`, H2 | Không; báo cáo riêng |
| Direct JUnit | JUnit/AssertJ trực tiếp, không context, không mock | JUnit 5, Jakarta Validator, Jackson | Không; không phải Mockito unit test |
| Full context | Toàn bộ Spring context | `@SpringBootTest` | Không; chỉ tồn tại ở `demo/`, được miễn trừ |

## 2. Users and use cases

- **Tác giả đề tài / hội đồng:** chạy một lệnh gate, đọc số liệu coverage theo lớp, phân biệt rõ
  unit test, standalone MVC, MVC slice và JPA slice khi viết báo cáo.
- **Người bảo trì backend:** có lưới an toàn cho HTTP contract, JPA query và security rule trước khi
  sửa code.
- **Agent/người tiếp nhận feature sau:** đọc spec, test matrix và handoff để biết lớp nào đã được
  khóa hành vi, lớp nào còn giới hạn.

Use case chính:

1. Chạy `mvn -q clean verify` từ `speed-backend/` và nhận kết quả pass/fail rõ ràng.
2. Khi một controller đổi status/message/field JSON, test fail với TC id cụ thể.
3. Khi một query repository sai thứ tự, sai điều kiện lọc hoặc vi phạm unique constraint, test JPA
   fail.
4. Khi validation DTO hoặc exception mapping đổi, test DTO/exception fail với message chính xác.
5. Khi security rule, CORS, CSRF hoặc session policy đổi, `SecurityConfigWebTest` fail.

## 3. Scope

### 3.1 In scope

| Package / lớp | Lớp mục tiêu | Số lượng | Nguồn | File test dự kiến |
|---|---|---|---|---|
| `controller/` | 9 controller | 9 | TEST-WEB `369ab5a`, import nguyên + 4 TC gap | `src/test/java/com/speed/delivery/controller/` |
| `security/JwtAuthenticationFilter` | filter | 1 | TEST-WEB `369ab5a`, import nguyên | `src/test/java/com/speed/delivery/security/JwtAuthenticationFilterTest.java` |
| `repository/` | 16 repository interface | 16 | viết mới | `src/test/java/com/speed/delivery/repository/` |
| `entity/` | 16 entity | 16 | viết mới | `src/test/java/com/speed/delivery/entity/` |
| `config/` | `SecurityConfig`, `SwaggerConfig` | 2 | viết mới | `src/test/java/com/speed/delivery/config/` |
| `exception/` | 6 exception + `GlobalExceptionHandler` | 7 | viết mới | `src/test/java/com/speed/delivery/exception/` |
| `dto/request/` | 8 request DTO | 8 | viết mới | `src/test/java/com/speed/delivery/dto/request/` |
| `dto/response/` | 14 response DTO (gồm `ApiResponse`) | 14 | viết mới | `src/test/java/com/speed/delivery/dto/response/` |
| Test support | `ControllerTestSupport` (import), `EntityFixtures`, `TestObjectMapper` | 3 | 1 import + 2 mới | `src/test/java/com/speed/delivery/controller/`, `.../support/` |
| Build gate | `pom.xml`, `lombok.config`, `GEMINI.md` | 3 | sửa | `speed-backend/pom.xml`, `speed-backend/lombok.config`, `skill_agent/GEMINI.md` |

Tổng: **73 lớp/interface mục tiêu** (9 controller, 1 filter, 16 repository, 16 entity, 2 config,
7 exception/handler, 8 request DTO, 14 response DTO).

Danh sách file test:

- **Import nguyên 7 file:** `ControllerTestSupport.java`, `AuthControllerTest.java`,
  `NotificationControllerTest.java`, `ReviewControllerTest.java`, `VoucherControllerTest.java`,
  `WalletControllerTest.java`, `security/JwtAuthenticationFilterTest.java`.
- **Import + thêm 1 TC gap (4 file):** `AdminControllerTest.java` (`AD-TC12`),
  `CustomerControllerTest.java` (`CU-TC07`), `DriverControllerTest.java` (`DR-TC11`),
  `OrderControllerTest.java` (`OR-TC11`).
- **Viết mới:** 16 `*RepositoryTest`, `EntityDefaultsAndLifecycleTest`, `SecurityConfigTest`,
  `SecurityConfigWebTest`, `SwaggerConfigTest`, `DomainExceptionTest`,
  `GlobalExceptionHandlerTest`, `RequestValidationTest`, `RequestDeserializationTest`,
  `ResponseSerializationTest`, `ApiResponseTest`, `EntityFixtures`, `TestObjectMapper`.

Các thay đổi test-only được phép:

- Thêm `speed-backend/lombok.config` với `lombok.addLombokGeneratedAnnotation = true` để JaCoCo bỏ
  qua thành viên do Lombok sinh (không đổi hành vi runtime).
- Chỉnh `src/test/resources/application-test.yml` **nếu** H2 cần `MODE=MySQL` để tương thích
  `columnDefinition = "TEXT"` hoặc cú pháp JPQL; mọi thay đổi phải là test-only và được ghi trong
  handoff.
- Thêm test support class trong `src/test/java`.

### 3.2 Out of scope

- **Frontend `speed-frontend/`:** không có test runner, ngoài thực nghiệm backend; không thêm
  Vitest/Jest/Playwright, không sửa component.
- **Thay đổi hành vi production:** không sửa controller/service/repository/entity/security để làm
  test dễ hơn. Chỉ cho phép sửa production nếu một test chứng minh bug và bug đó được liệt kê rõ
  trong spec này; hiện spec không liệt kê bug nào bắt buộc sửa.
- **Viết lại/xóa test hiện có:** 12 suite `service/impl/*Test.java`,
  `security/CustomUserDetailsServiceTest`, `security/JwtTokenProviderTest`, `SpeedApplicationTest`
  và hai test `demo/` được giữ nguyên. Không copy kỹ thuật của `demo/` vào suite thường.
- **Tạo lại controller/filter suite:** không tạo test class mới trùng fully-qualified name hoặc
  trùng hành vi với 11 file TEST-WEB. Không đổi tên TC id gốc của TEST-WEB.
- **Import tài liệu TEST-WEB:** không mang `specs/TEST-WEB/` hoặc `docs/handoff/TEST-WEB.md` vào
  feature này; TEST-WEB được xem là đã bị tiếp nhận.
- **Test `enums/`, `SpeedApplication`, 12 service impl in-scope, `JwtTokenProvider`,
  `CustomUserDetailsService`:** 12 service impl in-scope đã có test và vẫn chịu gate 90%; các lớp
  còn lại không có logic cần kiểm thử riêng trong feature này.
- **6 service impl ngoài phạm vi gate 12 lớp:** `AuditLogServiceImpl`, `EmailServiceImpl`,
  `FileStorageServiceImpl`, `MapServiceImpl`, `OTPServiceImpl`, `SMSServiceImpl`. Không mở rộng
  test/gate cho các lớp này trong feature này; nếu cần, tách feature riêng.
- **MySQL thật, Testcontainers, network, filesystem:** repository/entity chỉ dùng H2 in-memory.
- **Thêm `@SpringBootTest` mới:** không có lý do kỹ thuật; context đầy đủ đã có trong
  `SpringContextDemoTest` (được miễn trừ).
- **Mutation testing, performance test, load test, security penetration test, JaCoCo UI/Sonar.**
- **Thêm dependency Maven mới**, kể cả `@JsonTest`-only dependency; mọi thứ cần thiết đã có trong
  `spring-boot-starter-test`, `spring-security-test` và H2.
- **Sửa các điểm yếu hợp đồng đã quan sát** (chỉ ghi nhận, không sửa):
  - request chưa xác thực trả 403 thay vì 401 theo cấu hình hiện tại;
  - `VoucherController` với `discountType` không hợp lệ ném `IllegalArgumentException` và rơi vào
    handler generic (500);
  - thiếu query param bắt buộc rơi vào handler generic (500) thay vì 400;
  - `NotificationController.sendNotification` không validate title/message rỗng.

## 4. Functional requirements

- **FR-1 - Ghi nhận quyết định phạm vi:** cập nhật `GEMINI.md` để thay thế **toàn bộ đoạn hai câu**
  "service layer only"/"not unit-test targets" bằng hợp đồng kiểm thử nhiều tầng trong §11.8; sửa
  bullet pure-Mockito, bullet HP/ED/EX (cho phép `EX N/A` có lý do), gate thành
  `mvn -q clean verify`, và ghi TEST-WEB đã được tiếp nhận. Spec này là nguồn sự thật cho phạm vi.
- **FR-2 - Controller tests (tái sử dụng + gap):** 9 suite controller từ TEST-WEB được import; mỗi
  suite có ít nhất một HP, một ED và một EX sau khi thêm 4 TC gap; mọi endpoint trong §6.2 có ít
  nhất một HP; test dùng `.principal(...)`, không dùng `.with(user(...))` với `addFilters = false`;
  assert status, envelope, field JSON và delegation chính xác.
- **FR-3 - Repository data-slice tests:** mỗi repository có test `@DataJpaTest` + H2; mọi method
  truy vấn tự khai báo có HP và ED; các ràng buộc unique/FK có EX bằng
  `DataIntegrityViolationException` khi repository có unique constraint; thứ tự, phân trang và
  điều kiện lọc được assert. Sáu repository không có unique constraint được ghi `EX N/A` kèm lý do
  trong §11.4.
- **FR-4 - Entity tests:** 16 entity có test default builder và callback `@PrePersist`/`@PreUpdate`;
  giá trị non-default được giữ nguyên; mapping JPA được xác nhận gián tiếp qua repository slice.
  `EX N/A` vì entity không có hợp đồng ném exception (§11.5).
- **FR-5 - Config tests:** `SecurityConfig` được kiểm tra ở mức bean (BCrypt, CORS,
  `AuthenticationManager`) và mức rule (public/role/authenticated/OPTIONS/CORS/CSRF/STATELESS/
  swagger public paths); `SwaggerConfig` được kiểm tra metadata OpenAPI và security scheme.
- **FR-6 - Exception tests:** 6 exception class kiểm tra message/`@ResponseStatus`;
  `GlobalExceptionHandler` kiểm tra đủ 10 nhánh handler, status, body `ApiResponse`, message cố
  định và map lỗi validation. `VoucherExpiredException` và `PaymentFailedException` là hai TC riêng.
- **FR-7 - DTO tests:** 8 request DTO kiểm tra toàn bộ constraint và message; JSON đọc/ghi cho
  trường ngày/số; 14 response DTO kiểm tra tên field và round-trip Jackson; `ApiResponse` kiểm tra
  factory method và `NON_NULL`. `LoginRequest` kiểm tra riêng email blank, password blank, email
  invalid và password quá ngắn.
- **FR-8 - JWT filter tests (tái sử dụng):** `JwtAuthenticationFilterTest` từ TEST-WEB được import
  nguyên; 8 TC phủ header, token hợp lệ/không hợp lệ/blank, provider ném lỗi,
  `UserDetailsService` ném lỗi; assert `SecurityContextHolder`, interaction và chain luôn được gọi
  đúng một lần.
- **FR-9 - Coverage gate:** giữ nguyên rule 90% cho 12 service impl in-scope; thêm rule 90% CLASS
  cho controller, filter, config, handler, `ApiResponse`, entity và exception; thêm **hai rule
  `PACKAGE` 90%** cho `com.speed.delivery.dto.request` và `com.speed.delivery.dto.response`; thêm
  `lombok.config`. Repository interface không có gate line vì không có executable line.
- **FR-10 - Kỷ luật test:** TC id ổn định (TC gốc TEST-WEB giữ nguyên; TC mới theo
  `TC-<AREA>-...` hoặc `<CTRL>-TCnn` hiện có), `@DisplayName` tiếng Việt cho test method, fixture
  mới mỗi test, mock đúng biên, fail-fast, không `mockStatic`/`mockConstruction`, không
  `@Commit`/`@Rollback(false)`, dọn `SecurityContextHolder`.
- **FR-11 - Gate và bằng chứng:** gate `mvn -q clean verify` từ `speed-backend/` phải pass; handoff
  ghi command, thời gian, số test theo tầng, coverage từng lớp gate; không commit `target/`.
- **FR-12 - Không đổi hành vi production:** không sửa mã production (`src/main/java`,
  `src/main/resources`); chỉ được sửa build/test config (`pom.xml`, `lombok.config`,
  `src/test/resources`), tài liệu (`GEMINI.md`, spec/review/handoff). Các điểm yếu hợp đồng chỉ được
  characterization hoặc ghi "Known limitations", không sửa trong feature này.
- **FR-13 - Tiếp nhận TEST-WEB:** import đúng 11 file từ `369ab5a`; không tạo suite trùng; ghi
  commit nguồn trong handoff; xác nhận production trên `main` không đổi so với merge-base
  `30d8e24`; TEST-WEB được coi là superseded/absorbed.

## 5. Acceptance criteria

Mỗi AC nêu FR tương ứng. Chi tiết test case nằm trong §11.3-§11.6; AC chỉ ràng buộc kết quả kiểm
chứng được.

- **AC-1 (FR-1):** `skill_agent/GEMINI.md` được cập nhật trong chính feature này và thỏa tất cả:
  - `Select-String -Path skill_agent/GEMINI.md -Pattern 'The thesis experiment lives at the service layer only\.'`
    trả 0 kết quả.
  - `Select-String ... -Pattern 'Controllers, entities and repositories'` trả 0 kết quả.
  - `Select-String ... -Pattern 'are not unit-test targets here\.'` trả 0 kết quả.
  - `Select-String ... -Pattern 'A unit test is pure Mockito'` trả 0 kết quả; tồn tại câu mới
    "A pure unit test in the Mocking experiment is Mockito..." và mô tả direct JUnit cho
    exception/DTO.
  - `Select-String ... -Pattern 'Every suite covers three paths'` trả 0 kết quả; tồn tại quy tắc
    HP/ED/EX mới với `EX N/A` + "written justification" và câu cấm "fake exceptions".
  - `Select-String ... -Pattern 'mvn -q clean verify'` trả 1 kết quả trong Gates;
    `Select-String ... -Pattern 'mvn -q verify'` trả 0 kết quả.
  - Tồn tại `TEST-WEB`, `369ab5a`, "do not create duplicate controller or filter suites",
    `com.speed.delivery.dto.request`, `com.speed.delivery.dto.response` và `PACKAGE`.
  - Tiêu đề §11.8 của spec này không còn chữ "follow-up".
- **AC-2 (FR-13):** Đúng 11 file TEST-WEB có mặt; không có controller/filter test class trùng tên.
  Bảy file (`ControllerTestSupport`, Auth, Notification, Review, Voucher, Wallet,
  `JwtAuthenticationFilterTest`) giống byte-for-byte với `369ab5a`; bốn file Admin, Customer,
  Driver, Order giữ nguyên 100% TC gốc và chỉ thêm đúng một TC gap mỗi file. Handoff ghi commit
  nguồn `369ab5a`. `git diff --stat 30d8e24 main -- speed-backend/src/main speed-backend/pom.xml`
  rỗng (production không đổi giữa merge-base và `main`). Lệnh
  `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test` pass với **ít nhất 92 test**.
- **AC-3 (FR-2):** Chín suite controller có mặt và mỗi suite có đủ HP/ED/EX theo bảng §11.3:
  Auth 9/2/4, Admin 9/1/2, Customer 4/2/1, Driver 9/1/1, Notification 6/1/1, Order 7/2/2,
  Review 3/1/1, Voucher 7/2/1, Wallet 3/1/1; bốn gap TC `AD-TC12`, `CU-TC07`, `DR-TC11`,
  `OR-TC11` tồn tại và pass. Tổng controller **ít nhất 84 test**; cộng filter là **ít nhất 92**.
- **AC-4 (FR-2):** Mọi endpoint trong §6.2 có ít nhất một HP trong suite tương ứng. Các test có
  tham số `Authentication` dùng `.principal(authentication())` và assert service nhận đúng
  `AUTH_EMAIL`; không có test nào dùng `@AutoConfigureMockMvc(addFilters = false)` hoặc
  `.with(user(...))`. Validation fail-fast dùng `shouldHaveNoInteractions` cho service. Mapping
  endpoint → HP TC được ghi trong handoff.
- **AC-5 (FR-8):** `JwtAuthenticationFilterTest` pass 8 TC `JWT-F-TC01..08` (1 HP, 4 ED, 3 EX) theo
  §11.6.10; token hợp lệ set principal/authorities/details; token lỗi không set context; chain được
  gọi đúng một lần; `SecurityContextHolder` được clear sau mỗi test.
- **AC-6 (FR-3):** `UserRepositoryTest`, `RoleRepositoryTest`, `CustomerRepositoryTest`,
  `RefreshTokenRepositoryTest` pass với các TC tương ứng trong bảng §11.4; duplicate unique key ném
  `DataIntegrityViolationException`.
- **AC-7 (FR-3):** `DriverRepositoryTest`, `AddressRepositoryTest`, `WalletRepositoryTest`,
  `TransactionRepositoryTest` pass với các TC tương ứng trong bảng §11.4; thứ tự và điều kiện lọc
  đúng; `AddressRepositoryTest` và `TransactionRepositoryTest` ghi `EX N/A` đúng lý do.
- **AC-8 (FR-3):** `OrderRepositoryTest`, `OrderHistoryRepositoryTest`, `PaymentRepositoryTest`
  pass với các TC tương ứng trong bảng §11.4; `calculateRevenueAfter` chỉ cộng đơn `DELIVERED`, trả
  `ZERO` khi không có dòng; `OrderHistoryRepositoryTest` ghi `EX N/A` đúng lý do.
- **AC-9 (FR-3):** `VoucherRepositoryTest`, `ReviewRepositoryTest` pass với các TC tương ứng trong
  bảng §11.4; `findActiveVouchers` lọc đúng active/window/quota; average rating trả `null` khi không
  có review.
- **AC-10 (FR-3):** `NotificationRepositoryTest`, `OtpCodeRepositoryTest`, `LogRepositoryTest`
  pass với các TC tương ứng trong bảng §11.4; OTP lấy bản ghi mới nhất chưa dùng đúng purpose; cả
  ba ghi `EX N/A` đúng lý do.
- **AC-11 (FR-3):** §11.4 có đoạn "giá trị và giới hạn" nói rõ repository test có ý nghĩa dù không
  đổi production query (parse query, execute trên schema H2, ordering/filter/unique) và giới hạn
  (H2 ≠ MySQL, không test isolation/concurrency, không thay integration test MySQL); không sửa
  query production trong feature này. Handoff lặp lại giới hạn này.
- **AC-12 (FR-4):** `EntityDefaultsAndLifecycleTest` phủ đủ 16 entity, mỗi entity có 1 HP (default
  + callback) và 1 ED (giá trị non-default được giữ); assert callback set đúng timestamp và
  `onUpdate` không đổi `createdAt`; suite ghi `EX N/A` đúng lý do.
- **AC-13 (FR-5):** `SecurityConfigTest` pass các TC §11.6.1: BCrypt encode/match, CORS split
  origin/method/header/credential/maxAge, `authenticationManager` delegation; `EX N/A` đúng lý do.
- **AC-14 (FR-5):** `SecurityConfigWebTest` pass 16 TC §11.6.2, gồm: probe controller được đăng ký
  bằng `@Import(ProbeController.class)` và có smoke test mapping; `/auth/**` public;
  `/swagger-ui/**`, `/v3/api-docs/**`, `/swagger-ui.html` public; OPTIONS public; `/admin/**` cần
  `ROLE_ADMIN`; `/drivers/**` cần `ROLE_DRIVER`; `/customers/**` cần `ROLE_CUSTOMER`; request khác
  cần authenticated; GET `/orders/probe` không auth trả 403; sai role trả 403; CORS allowed/denied;
  CSRF disabled; `SessionCreationPolicy.STATELESS` không tạo session; Bearer token invalid không
  gây 500.
- **AC-15 (FR-5):** `SwaggerConfigTest` pass các TC §11.6.3: title, version, description, contact,
  security scheme `Bearer Authentication` kiểu HTTP/bearer/JWT; ED-01 xác nhận đúng một scheme/
  requirement; `EX N/A` đúng lý do.
- **AC-16 (FR-6):** `DomainExceptionTest` pass các TC §11.6.4: message constructor, format 3 tham
  số của `ResourceNotFoundException`, `@ResponseStatus` đúng cho 4 exception, 2 exception không có
  annotation; `VoucherExpiredException` và `PaymentFailedException` là hai TC riêng; `EX N/A` đúng
  lý do.
- **AC-17 (FR-6):** `GlobalExceptionHandlerTest` pass các TC §11.6.5: đủ 10 handler trả đúng
  status/body; message cố định cho `BadCredentials`, `AccessDenied`, generic; validation map đủ
  field/message; generic exception không rò rỉ message gốc.
- **AC-18 (FR-7):** `RequestValidationTest` pass các TC §11.6.6: 8 DTO hợp lệ không có violation;
  mỗi constraint có ít nhất một test vi phạm với message chính xác; `LoginRequest` có 4 ED riêng
  (email blank, email invalid, password blank, password quá ngắn).
- **AC-19 (FR-7):** `RequestDeserializationTest` pass 6 TC §11.6.7: 2 HP đọc đúng ngày/số, 1 ED
  field optional bị bỏ qua, 3 EX ngày sai định dạng/số sai kiểu ném
  `JsonProcessingException`/`InvalidFormatException`.
- **AC-20 (FR-7):** `ResponseSerializationTest` và `ApiResponseTest` pass các TC §11.6.8-§11.6.9:
  đúng tên field camelCase, round-trip giữ giá trị, null field được serialize đúng hợp đồng,
  `ApiResponse` bỏ field null và giữ timestamp dạng ISO string; hai suite ghi `EX N/A` đúng lý do.
- **AC-21 (FR-9):** `pom.xml` giữ nguyên rule 12 service; thêm một rule CLASS 90% cho
  controller/filter/config/handler/`ApiResponse`/entity/exception và **hai rule PACKAGE 90%** cho
  `com.speed.delivery.dto.request` và `com.speed.delivery.dto.response`. Không còn rule BUNDLE nào
  dùng includes lớp DTO. `speed-backend/lombok.config` tồn tại với 2 dòng cấu hình. `jacoco:check`
  chạy trong `verify`, không bị skip.
- **AC-22 (FR-9):** `mvn -q clean verify` pass; báo cáo JaCoCo cho thấy 12 service in-scope ≥90%
  line, các lớp gate mới ≥90% line, hai package DTO ≥90% line (hoặc không có executable line sau
  Lombok filter, khi đó rule pass với tổng 0 dòng — ghi rõ trong handoff); repository không có gate.
- **AC-23 (FR-10):** Rà soát toàn bộ test mới: đúng annotation theo tầng, không `@SpringBootTest`
  mới, không `mockStatic`/`mockConstruction`, không `Thread.sleep`, không `@Commit`/
  `@Rollback(false)`, fixture mới trong `@BeforeEach` hoặc builder cục bộ, TC id + `@DisplayName`
  tiếng Việt cho test method, fail-fast ở các ED/EX yêu cầu, TC gốc TEST-WEB không bị đổi tên.
- **AC-24 (FR-11):** Chạy `mvn -q clean verify` từ `speed-backend/` thành công;
  `docs/handoff/TEST-NON-SERVICE.md` ghi command, tổng test, thời gian, số test theo tầng (unit
  Mockito/standalone MVC/MVC slice/JPA slice/direct JUnit), coverage từng lớp gate, xác nhận 12
  service in-scope ≥90%, mapping endpoint → HP TC và commit nguồn TEST-WEB; không có file `target/`
  nào được commit.
- **AC-25 (FR-12):** `git status --porcelain` (hoặc `git diff --name-only main` cộng file
  untracked) không có thay đổi dưới `speed-backend/src/main/java` hoặc
  `speed-backend/src/main/resources`; chỉ có test, `src/test/resources`, `pom.xml`,
  `lombok.config`, `GEMINI.md`, spec/review/handoff. Các điểm yếu ở §3.2 được ghi "Known
  limitations" thay vì sửa.

## 6. Data and API contract

### 6.1 Response envelope

Mọi response controller dùng `com.speed.delivery.dto.response.ApiResponse<T>`:

| Field | Kiểu | Quy tắc |
|---|---|---|
| `success` | boolean | `true` cho success, `false` cho error |
| `message` | String | message nghiệp vụ hoặc "Thành công" |
| `data` | T | payload; có thể null |
| `errors` | Map<String,String> | chỉ dùng cho validation error |
| `timestamp` | LocalDateTime | giá trị mặc định khi build; serialize dạng ISO-8601 string (không phải epoch) |

`@JsonInclude(NON_NULL)` bỏ `data`/`errors` khi null. Test phải assert tên field và việc bỏ null.

### 6.2 Controller status và message

| Controller | Endpoint | Status | Message mặc định |
|---|---|---|---|
| Auth | POST `/auth/register` | 201 | "Đăng ký thành công" |
| Auth | POST `/auth/login` | 200 | "Đăng nhập thành công" |
| Auth | POST `/auth/refresh` | 200 | "Token refreshed" |
| Auth | POST `/auth/forgot-password` | 200 | "OTP đã được gửi đến email của bạn" |
| Auth | POST `/auth/reset-password` | 200 | "Mật khẩu đã được đặt lại thành công" |
| Auth | PUT `/auth/change-password` | 200 | "Đổi mật khẩu thành công" |
| Auth | POST `/auth/logout` | 200 | "Đăng xuất thành công" |
| Auth | GET `/auth/profile` | 200 | "Thành công" (factory `success(data)`) |
| Auth | PUT `/auth/profile` | 200 | "Cập nhật thành công" |
| Admin | GET `/admin/dashboard` | 200 | "Thành công" |
| Admin | GET `/admin/users` | 200 | "Thành công" |
| Admin | GET `/admin/users/{id}` | 200 | "Thành công" |
| Admin | PUT `/admin/users/{id}/toggle-active` | 200 | `true`: "Đã kích hoạt"; `false`: "Đã vô hiệu hóa" |
| Admin | DELETE `/admin/users/{id}` | 200 | "Đã xóa người dùng" |
| Admin | GET `/admin/logs` | 200 | "Thành công" |
| Admin | GET `/admin/logs/user/{userId}` | 200 | "Thành công" |
| Admin | GET `/admin/orders` | 200 | "Thành công" |
| Customer | GET `/customers/{id}/addresses` | 200 | "Thành công" |
| Customer | POST `/customers/{id}/addresses` | 201 | "Thêm địa chỉ thành công" |
| Customer | PUT `/customers/{id}/addresses/{addressId}` | 200 | "Thành công" |
| Customer | DELETE `/customers/{id}/addresses/{addressId}` | 200 | "Xóa địa chỉ thành công" |
| Driver | PUT `/drivers/{id}/availability` | 200 | `true`: "Đã bật nhận đơn"; `false`: "Đã tắt nhận đơn" |
| Driver | POST `/drivers/{id}/orders/{orderId}/accept` | 200 | "Nhận đơn thành công" |
| Driver | POST `/drivers/{id}/orders/{orderId}/reject` | 200 | "Đã từ chối đơn hàng" |
| Driver | PUT `/drivers/{id}/orders/{orderId}/complete` | 200 | "Giao hàng thành công" |
| Driver | GET `/drivers/{id}/orders` | 200 | "Thành công" |
| Driver | GET `/drivers/{id}/available-orders` | 200 | "Thành công" |
| Driver | GET `/drivers/{id}/earnings` | 200 | "Thành công" |
| Driver | GET `/drivers/{id}` | 200 | "Thành công" |
| Notification | GET `/notifications/user/{userId}` | 200 | "Thành công" |
| Notification | PUT `/notifications/{id}/read` | 200 | "Đã đánh dấu đã đọc" |
| Notification | DELETE `/notifications/{id}` | 200 | "Đã xóa thông báo" |
| Notification | GET `/notifications/user/{userId}/unread-count` | 200 | "Thành công" |
| Notification | POST `/notifications` | 200 | "Đã gửi thông báo" |
| Notification | POST `/notifications/order` | 200 | "Đã gửi thông báo đơn hàng" |
| Order | POST `/orders` | 201 | "Tạo đơn hàng thành công" |
| Order | GET `/orders/{id}` | 200 | "Thành công" |
| Order | GET `/orders/{id}/history` | 200 | "Thành công" |
| Order | GET `/orders/code/{orderCode}` | 200 | "Thành công" |
| Order | GET `/orders/customer/{customerId}` | 200 | "Thành công" |
| Order | PUT `/orders/{id}/status` | 200 | "Thành công" |
| Order | PUT `/orders/{id}/cancel` | 200 | "Thành công" |
| Review | POST `/reviews` | 201 | "Đánh giá thành công" |
| Review | GET `/reviews/order/{orderId}` | 200 | "Thành công" |
| Review | GET `/reviews/driver/{driverId}` | 200 | "Thành công" |
| Voucher | GET `/vouchers/active` | 200 | "Thành công" |
| Voucher | GET `/vouchers` | 200 | "Thành công" |
| Voucher | PUT `/vouchers/{id}/toggle` | 200 | "Đã cập nhật trạng thái voucher" |
| Voucher | GET `/vouchers/{id}` | 200 | "Thành công" |
| Voucher | POST `/vouchers/validate` | 200 | "Voucher hợp lệ" |
| Voucher | POST `/vouchers` | 201 | "Tạo voucher thành công" |
| Wallet | GET `/wallets/driver/{driverId}` | 200 | "Thành công" |
| Wallet | GET `/wallets/driver/{driverId}/transactions` | 200 | "Thành công" |
| Wallet | POST `/wallets/driver/{driverId}/withdraw` | 200 | "Rút tiền thành công" |

Controller test phải assert `$.success=true`, `$.message` (khi có message riêng), `$.data` (field
đại diện) và verify service được gọi đúng tham số. 54 endpoint trong bảng này map tới ít nhất một
HP TC của 9 suite đã import; handoff ghi mapping.

### 6.3 Exception → HTTP status

| Exception / handler input | Status | Body `message` |
|---|---|---|
| `ResourceNotFoundException` | 404 | `ex.getMessage()` |
| `DuplicateResourceException` | 409 | `ex.getMessage()` |
| `BadRequestException` | 400 | `ex.getMessage()` |
| `UnauthorizedException` | 401 | `ex.getMessage()` |
| `BadCredentialsException` | 401 | "Email hoặc mật khẩu không chính xác" |
| `AccessDeniedException` | 403 | "Bạn không có quyền truy cập tài nguyên này" |
| `PaymentFailedException` | 402 | `ex.getMessage()` |
| `VoucherExpiredException` | 400 | `ex.getMessage()` |
| `MethodArgumentNotValidException` | 400 | "Dữ liệu không hợp lệ" + `errors` map |
| `Exception` khác | 500 | "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau." |

### 6.4 Security contract (`SecurityConfig`)

| Rule | Match | Yêu cầu |
|---|---|---|
| Public | `/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/swagger-ui.html` | Không cần auth |
| Preflight | `OPTIONS /**` | Không cần auth |
| Admin | `/admin/**` | `ROLE_ADMIN` |
| Driver | `/drivers/**` | `ROLE_DRIVER` |
| Customer | `/customers/**` | `ROLE_CUSTOMER` |
| Khác | mọi request còn lại | authenticated |
| CSRF | toàn bộ | disabled |
| Session | toàn bộ | `STATELESS` (không tạo `HttpSession`) |
| CORS | `app.cors.allowed-origins` split theo `,` | methods GET/POST/PUT/DELETE/PATCH/OPTIONS; headers `*`; credentials true; maxAge 3600 |

Hành vi hiện tại cần characterization: request chưa auth tới endpoint được bảo vệ trả **403** (không
phải 401) do không cấu hình `AuthenticationEntryPoint`. Đây là "Known limitation", không sửa.

### 6.5 DTO validation contract

| DTO | Field | Constraint | Message |
|---|---|---|---|
| `AddressRequest` | `contactName` | `@NotBlank` | "Tên liên hệ không được để trống" |
| | `contactPhone` | `@NotBlank` | "SĐT liên hệ không được để trống" |
| | `addressLine` | `@NotBlank` | "Địa chỉ không được để trống" |
| `ChangePasswordRequest` | `currentPassword` | `@NotBlank` | "Mật khẩu hiện tại không được để trống" |
| | `newPassword` | `@NotBlank` | "Mật khẩu mới không được để trống" |
| | `newPassword` | `@Size(6..100)` | "Mật khẩu mới phải từ 6 đến 100 ký tự" |
| `CreateOrderRequest` | `pickupAddress` | `@NotBlank` | "Địa chỉ lấy hàng không được để trống" |
| | `pickupContactName` | `@NotBlank` | "Tên người gửi không được để trống" |
| | `pickupContactPhone` | `@NotBlank` | "SĐT người gửi không được để trống" |
| | `deliveryAddress` | `@NotBlank` | "Địa chỉ giao hàng không được để trống" |
| | `deliveryContactName` | `@NotBlank` | "Tên người nhận không được để trống" |
| | `deliveryContactPhone` | `@NotBlank` | "SĐT người nhận không được để trống" |
| | `deliveryType` | `@NotBlank` | "Loại giao hàng không được để trống" |
| | `packageWeight` | `@DecimalMin("0.0")` | "Khối lượng không hợp lệ" |
| `LoginRequest` | `email` | `@NotBlank` | "Email không được để trống" |
| | `email` | `@Email` | "Email không hợp lệ" |
| | `password` | `@NotBlank` | "Mật khẩu không được để trống" |
| | `password` | `@Size(min=6)` | "Mật khẩu phải có ít nhất 6 ký tự" |
| `RefreshTokenRequest` | `refreshToken` | `@NotBlank` | "Refresh token không được để trống" |
| `RegisterRequest` | `email` | `@NotBlank` | "Email không được để trống" |
| | `email` | `@Email` | "Email không hợp lệ" |
| | `password` | `@NotBlank` | "Mật khẩu không được để trống" |
| | `password` | `@Size(6..100)` | "Mật khẩu phải từ 6 đến 100 ký tự" |
| | `fullName` | `@NotBlank` | "Họ tên không được để trống" |
| | `fullName` | `@Size(2..100)` | "Họ tên phải từ 2 đến 100 ký tự" |
| | `phone` | `@NotBlank` | "Số điện thoại không được để trống" |
| | `phone` | `@Pattern("^0[0-9]{9}$")` | "Số điện thoại không hợp lệ" |
| | `role` | `@NotBlank` | "Vai trò không được để trống" |
| `UpdateProfileRequest` | `fullName` | `@Size(2..100)` | "Họ tên phải từ 2 đến 100 ký tự" |
| `VoucherRequest` | `code` | `@NotBlank` | "Mã voucher không được để trống" |
| | `discountType` | `@NotBlank` | "Loại giảm giá không được để trống" |
| | `discountValue` | `@NotNull` | "Giá trị giảm không được để trống" |
| | `discountValue` | `@Positive` | "Giá trị giảm phải lớn hơn 0" |
| | `startDate` | `@NotNull` | "Ngày bắt đầu không được để trống" |
| | `endDate` | `@NotNull` | "Ngày kết thúc không được để trống" |

### 6.6 Entity contract

- Unique: `User.email`, `User.phone`, `Role.name`, `Customer.user`, `Driver.user`, `Wallet.driver`,
  `Order.orderCode`, `Voucher.code`, `Payment.order`, `Review.order`, `RefreshToken.token`.
- Enum lưu dạng `STRING`: `Driver.status`, `Order.status`, `Order.deliveryType`,
  `Payment.paymentMethod`, `Payment.paymentStatus`, `Voucher.discountType`,
  `Notification.type`, `Transaction.type`, `OrderHistory.status`.
- Entity có cả `createdAt` và `updatedAt`: `User`, `Customer`, `Driver`, `Address`, `Order`,
  `Payment`, `Wallet`, `Voucher`; callback `onCreate` set cả hai, `onUpdate` chỉ set `updatedAt`.
- Entity chỉ có `createdAt`: `OrderHistory`, `Transaction`, `Notification`, `OtpCode`,
  `RefreshToken`, `Review`, `Role`, `Log`; callback `onCreate` set `createdAt`.
- `Log.details` dùng `columnDefinition = "TEXT"`; đây là điểm cần kiểm tra tương thích H2. Nếu H2
  từ chối `TEXT`, thêm `MODE=MySQL` vào URL test-only và ghi handoff.

### 6.7 Repository query contract

Chi tiết method và TC nằm trong §11.4. Các quy tắc bắt buộc:

- Derived query đúng tên field, đúng chiều `OrderBy...Desc`, có phân trang khi trả `Page`.
- `OrderRepository.calculateRevenueAfter` chỉ cộng `totalPrice` của đơn `DELIVERED` có
  `createdAt >= startDate`; không có dòng trả `BigDecimal.ZERO` nhờ `COALESCE`.
- `VoucherRepository.findActiveVouchers` lọc `isActive = true`, `startDate <= now`,
  `endDate >= now`, `usedCount < usageLimit`.
- `ReviewRepository.calculateAverageRatingByDriverId` trả `null` khi không có review.
- `RefreshTokenRepository.revokeAllByUserId` là `@Modifying`; test phải flush/clear trước khi assert.
- `OtpCodeRepository` lấy bản ghi mới nhất (`OrderByCreatedAtDesc`) chưa dùng đúng `purpose`.

### 6.8 Filter contract

- Lấy header `Authorization`; chỉ nhận tiền tố chính xác `"Bearer "`; token là phần sau 7 ký tự.
- Nếu token có text và `validateToken` trả true: lấy email, load `UserDetails`, tạo
  `UsernamePasswordAuthenticationToken(principal, null, authorities)`, set details từ request, set
  vào `SecurityContextHolder`.
- Nếu không có token/không phải Bearer/token rỗng/không hợp lệ: không set auth.
- Mọi exception trong khối try bị bắt và log; filter không ném ra ngoài.
- `filterChain.doFilter(request, response)` luôn được gọi đúng một lần, kể cả khi lỗi (fail-open).

## 7. UI/UX behaviour

Không áp dụng. Frontend nằm ngoài phạm vi; không có thay đổi UI/UX.

## 8. Edge cases and error handling

### 8.1 Controller (suite TEST-WEB đã import + 4 gap)

- Body vi phạm nhiều constraint cùng lúc → 400, `errors` chứa đủ field/message; service không được
  gọi (fail-fast).
- Body JSON sai kiểu/ngày sai định dạng → 400 nếu `HttpMessageNotReadableException` được handler
  xử lý; nếu rơi vào handler generic thì ghi nhận là khoảng trống (xem §3.2), không sửa.
- Thiếu query param bắt buộc, sai kiểu `boolean`/`BigDecimal`/`int` → hành vi hiện tại là 500 qua
  handler generic; không đưa vào AC bắt buộc, ghi "Known limitations".
- Danh sách rỗng → 200, `data` là `[]`; `Page` rỗng → `content: []` (`AD-TC12`, `DR-TC11`).
- `comment` của review là optional → `null` được truyền nguyên vào service.
- Toggle boolean `true`/`false` → message tương ứng.
- Hai endpoint Order có `Authentication`: nếu `authService.getProfile` ném lỗi, `orderService` không
  được gọi (`OR-TC11`).
- `VoucherController.createVoucher` với `discountType` không hợp lệ → 500 (characterization, không
  sửa); không đưa vào test bắt buộc.

### 8.2 Repository/entity

- Không tìm thấy → `Optional.empty()`/list rỗng/`Page` rỗng; không ném exception.
- Unique constraint trùng → `DataIntegrityViolationException` khi `saveAndFlush`.
- `countByStatus`/`countOrdersAfter` không có dòng → 0.
- `calculateRevenueAfter` không có dòng → `BigDecimal.ZERO`.
- `calculateAverageRatingByDriverId` không có review → `null`.
- `findTop10ByOrderByTotalDeliveriesDesc` với ít hơn 10 bản ghi → trả tất cả, đúng thứ tự.
- `findActiveVouchers`: loại inactive, startDate tương lai, endDate quá khứ, usedCount = usageLimit;
  biên `startDate = now` và `endDate = now` được tính là active.
- OTP: bản ghi used, sai purpose, cũ hơn không được chọn.
- Refresh token đã revoke không được `findByTokenAndIsRevokedFalse` trả về.
- Ordering test dùng timestamp cố định (set bằng `JdbcTemplate`/native SQL sau insert) để không phụ
  thuộc độ phân giải thời gian.
- Entity: field optional null vẫn hợp lệ; giá trị non-default không bị callback ghi đè ngoài
  timestamp.

### 8.3 DTO

- `@NotBlank` coi chuỗi toàn khoảng trắng là vi phạm.
- `@Email` với chuỗi không có `@`/domain; `@Pattern` phone với số không bắt đầu bằng 0 hoặc không
  đủ 10 chữ số.
- Boundary: password/fullName đúng min/max; vượt 1 ký tự; `packageWeight = 0` hợp lệ, âm vi phạm;
  `discountValue = 0` vi phạm.
- `LoginRequest`: email blank và password blank là hai ED riêng, không gộp.
- JSON: `LocalDateTime` sai định dạng → `JsonProcessingException`; số dạng chuỗi → 
  `InvalidFormatException`.
- `ApiResponse` với `data`/`errors` null → hai field đó không xuất hiện trong JSON.

### 8.4 Security/filter

- Không header, header không phải Bearer, token rỗng, token sai → không auth, chain vẫn chạy.
- Provider ném `ExpiredJwtException`/`RuntimeException` → filter nuốt lỗi, chain chạy, không auth.
- `CustomUserDetailsService` ném `UsernameNotFoundException` → filter nuốt lỗi, chain chạy.
- Request chưa auth tới endpoint bảo vệ → 403 (characterization), gồm GET `/orders/probe`.
- Đúng role → vào controller; sai role → 403.
- CORS origin không nằm trong allowlist → 403; origin hợp lệ → có header CORS.
- CSRF disabled: POST authenticated không cần CSRF token.
- `STATELESS`: request authenticated qua filter thật không tạo `HttpSession`
  (`request.getSession(false) == null`).
- Swagger public paths `/swagger-ui/**`, `/v3/api-docs/**`, `/swagger-ui.html` trả 200 không auth.

## 9. Reuse plan

### 9.1 Tái sử dụng hiện có

- **11 file TEST-WEB tại `369ab5a`:** 9 controller suite + `ControllerTestSupport` +
  `JwtAuthenticationFilterTest`. Import nguyên, không thiết kế lại.
- `spring-boot-starter-test` đã có JUnit 5, Mockito, AssertJ, MockMvc, Jackson, JsonPath.
- `spring-security-test` đã có cho `user()`/`@WithMockUser`/`SecurityMockMvcRequestPostProcessors`.
- `h2` đã có scope test; `src/test/resources/application-test.yml` đã cấu hình H2.
- `ApiResponse` là envelope duy nhất; không tạo response wrapper mới.
- `GlobalExceptionHandler` là nơi duy nhất map exception; test trực tiếp class này, không tạo handler
  song song.
- `EntityFixtures` (mới) dùng chung cho repository/entity test; builder tạo instance mới mỗi lần,
  không static mutable state.
- `TestObjectMapper` (mới) tạo `ObjectMapper` với `JavaTimeModule` và
  `WRITE_DATES_AS_TIMESTAMPS=false`, dùng chung cho DTO test.
- Không thêm dependency Maven mới. `@MockitoBean` (Spring Framework 6.2/Boot 3.4) thay cho
  `@MockBean` deprecated.

### 9.2 Không tái sử dụng / không copy

- Không copy `MockingDemoTest`/`SpringContextDemoTest` vào suite thường.
- Không tạo test utility mock toàn cục; mock khai báo trực tiếp trong từng test class.
- Không tạo base class ẩn hành vi; `ControllerTestSupport` chỉ gom harness MVC, không gom
  assertion của từng controller.
- Không tạo controller test class mới khi đã có file TEST-WEB cùng tên; chỉ thêm TC gap vào file
  tương ứng.

## 10. Non-functional requirements

- **Cô lập:** unit Mockito không Spring/DB/mạng; standalone MVC không Spring context; MVC slice
  chỉ security context tối thiểu; JPA slice dùng H2 in-memory; direct JUnit không context; không
  MySQL, không filesystem, không gọi HTTP ngoài.
- **Tất định:** không phụ thuộc thứ tự test; không `Thread.sleep`; timestamp test dùng giá trị cố
  định; `@DataJpaTest` rollback mặc định; không `@Commit`/`@Rollback(false)`.
- **Hiệu năng:** toàn bộ `mvn -q clean verify` hoàn tất trong ≤ 5 phút trên máy phát triển tham
  chiếu; handoff ghi thời gian thực tế. Không dùng `@DirtiesContext` trừ khi bắt buộc và phải giải
  thích.
- **Coverage:** 12 service impl giữ ≥90% line; các lớp ngoài service có logic đạt ≥90% line theo
  §11.7; hai package DTO đạt ≥90% line theo rule PACKAGE (có thể vacuous nếu không còn dòng thực
  thi sau Lombok filter — ghi rõ trong handoff).
- **Khả năng đọc:** TC id xuất hiện trong tên method hoặc `@DisplayName`; `@DisplayName` tiếng Việt
  cho test method theo style hiện có; một hành vi mỗi test; TC gốc TEST-WEB giữ nguyên id.
- **Trung thực học thuật:** số liệu unit test (Mockito thuần) và standalone/slice test được báo cáo
  riêng; không trộn vào thực nghiệm so sánh Mock/không Mock.
- **Không rò rỉ secret:** không log token/secret; test dùng secret giả trong profile test.
- **Không trùng lặp:** không có hai test class cùng fully-qualified name; không có suite controller/
  filter thứ hai cho cùng SUT.

## 11. Test and verification plan

### 11.1 Kỹ thuật theo package

| Package / lớp | Kỹ thuật | Lý do |
|---|---|---|
| Controller | **Standalone MVC** (import TEST-WEB): `MockMvcBuilders.standaloneSetup(controller)` + `setControllerAdvice(new GlobalExceptionHandler())` + `PageableHandlerMethodArgumentResolver`; `@Mock` service, `@InjectMocks` controller; auth bằng `.principal(authentication())` | Kiểm tra HTTP contract/validation/delegation mà không cần Spring context; đây là kỹ thuật đã được TEST-WEB kiểm chứng 88 test pass |
| Filter | **Mockito thuần** (import TEST-WEB): mock `JwtTokenProvider`, `CustomUserDetailsService`, `FilterChain`; dùng `MockHttpServletRequest`/`MockHttpServletResponse` thật; gọi `doFilter` | Cô lập filter; không static mock |
| Repository | `@DataJpaTest` + `@AutoConfigureTestDatabase(replace = Replace.NONE)` + `@ActiveProfiles("test")`, H2, `TestEntityManager`/`JdbcTemplate` | Parse method/JPQL khi khởi tạo context và thực thi trên schema H2 mới xác nhận query, ordering, unique; mock repository sẽ vô nghĩa |
| Entity | JUnit 5 trực tiếp, test class cùng package `com.speed.delivery.entity` để gọi callback protected | Kiểm tra default/callback tất định, không cần context; mapping JPA đã được repository slice phủ |
| `SecurityConfig` | JUnit trực tiếp cho bean method + `@WebMvcTest` với probe controller, `@Import(SecurityConfig.class, JwtAuthenticationFilter.class, ProbeController.class)` | Bean method kiểm tra giá trị; rule cần filter chain thật |
| `SwaggerConfig` | JUnit trực tiếp gọi `speedOpenAPI()` | Không có dependency; không cần context |
| Exception / handler | JUnit trực tiếp gọi constructor/handler method | Handler là hàm thuần; không cần MockMvc |
| Request DTO | Jakarta `Validator` (`Validation.buildDefaultValidatorFactory()`) | Kiểm tra annotation/message thật, nhanh, không context |
| Response DTO / `ApiResponse` | Jackson `ObjectMapper` trực tiếp qua `TestObjectMapper` | Không có custom serializer; `@WebMvcTest` không cần cho DTO |
| `JwtAuthenticationFilter` | Mockito thuần (import TEST-WEB), cùng package `security`, gọi `doFilter` | Cô lập filter; mock request/response/chain/provider/userDetailsService |

Không dùng `@JsonTest` vì các DTO không có custom serializer/deserializer và mapping Jackson của app
đã được standalone controller test phủ một phần; dùng `ObjectMapper` trực tiếp rẻ hơn và đủ mạnh.
Không dùng `@SpringBootTest` mới.

### 11.2 Dependency/seam table

| SUT | Dependency / seam | Quyết định | Ghi chú |
|---|---|---|---|
| Controller | Service interface (`AuthService`, `AdminService`, ...) | `mock` | `@Mock`; không mock entity/DTO |
| Controller | `Authentication` | `real` | `.principal(new UsernamePasswordAuthenticationToken(...))`; không mock `Authentication`; không dùng `.with(user(...))` khi filter tắt |
| Controller | `GlobalExceptionHandler`, `PageableHandlerMethodArgumentResolver` | `real` | Harness `ControllerTestSupport` |
| Repository | `EntityManager`, H2 DataSource | `real` | `@DataJpaTest`; không mock repository/entity |
| Entity | Không có dependency | `real` | Gọi callback trực tiếp |
| `SecurityConfig` | `JwtAuthenticationFilter` | `mock` (unit) / `real` (web slice) | Unit chỉ cần constructor; web slice dùng filter thật với dependency mock |
| `SecurityConfig` | `AuthenticationConfiguration` | `mock` | Chỉ test delegation của `authenticationManager` |
| `SecurityConfig` | `HttpSecurity`, `CorsConfigurationSource` | `real` | Web slice/`MockHttpServletRequest` |
| `SecurityConfigWebTest` | `JwtTokenProvider`, `CustomUserDetailsService` | `mock` | `@MockitoBean` |
| `SecurityConfigWebTest` | `ProbeController` | `real` | Nested static `@RestController`, đăng ký bằng `@Import(ProbeController.class)` |
| `JwtAuthenticationFilter` | `JwtTokenProvider` | `mock` | Không static mock |
| `JwtAuthenticationFilter` | `CustomUserDetailsService` | `mock` | Lớp không final, Mockito 5 mock được |
| `JwtAuthenticationFilter` | `HttpServletRequest`, `HttpServletResponse` | `real` | `MockHttpServletRequest`/`MockHttpServletResponse` |
| `JwtAuthenticationFilter` | `FilterChain` | `mock` | Assert chain gọi đúng một lần |
| Exception handler | Không có dependency | `real` | Gọi trực tiếp |
| DTO | `Validator`, `ObjectMapper` | `real` | Không mock |

Không mock: SUT, entity, DTO, value object, `ApiResponse`, builder Lombok.

### 11.3 Controller + filter test-case matrix (tái sử dụng TEST-WEB)

Quy ước chung cho 9 suite controller đã import:

- Annotation: `@ExtendWith(MockitoExtension.class)`, `@Mock` service, `@InjectMocks` controller,
  kế thừa `ControllerTestSupport`; `MockMvc` dựng bằng `MockMvcBuilders.standaloneSetup`.
- Endpoint có `Authentication`: dùng `.principal(authentication())` với `AUTH_EMAIL`; không dùng
  `@AutoConfigureMockMvc(addFilters = false)` và không dùng `.with(user(...))`.
- HP: status, `success`, message/data; `then(service).should()` với `ArgumentCaptor` khi payload là
  điểm kiểm tra.
- ED: 400 từ validation hoặc danh sách/Page rỗng; `then(service).shouldHaveNoInteractions()` khi
  validation fail-fast.
- EX: mock service ném exception; assert status/message từ §6.3; verify không có call thừa.
- TC id gốc giữ nguyên (`AU-TCnn`, `AD-TCnn`, ...); không đổi tên.

| Suite (import từ `369ab5a`) | HP | ED | EX | Tổng |
|---|---|---|---|---|
| `AuthControllerTest` | `AU-TC01..09` (9) | `AU-TC14..15` (2) | `AU-TC10..13` (4) | 15 |
| `AdminControllerTest` | `AD-TC01..09` (9) | `AD-TC12` (1, gap) | `AD-TC10..11` (2) | 12 |
| `CustomerControllerTest` | `CU-TC01..04` (4) | `CU-TC05..06` (2) | `CU-TC07` (1, gap) | 7 |
| `DriverControllerTest` | `DR-TC01..09` (9) | `DR-TC11` (1, gap) | `DR-TC10` (1) | 11 |
| `NotificationControllerTest` | `NO-TC01..06` (6) | `NO-TC08` (1) | `NO-TC07` (1) | 8 |
| `OrderControllerTest` | `OR-TC01..07` (7) | `OR-TC08..09` (2) | `OR-TC10..11` (2; `OR-TC11` gap) | 11 |
| `ReviewControllerTest` | `RE-TC01..03` (3) | `RE-TC05` (1) | `RE-TC04` (1) | 5 |
| `VoucherControllerTest` | `VO-TC01..07` (7) | `VO-TC08`, `VO-TC10` (2) | `VO-TC09` (1) | 10 |
| `WalletControllerTest` | `WA-TC01..03` (3) | `WA-TC05` (1) | `WA-TC04` (1) | 5 |
| **Controller subtotal** | **57** | **13** | **14** | **84** |
| `JwtAuthenticationFilterTest` | `JWT-F-TC01` (1) | `JWT-F-TC02..05` (4) | `JWT-F-TC06..08` (3) | 8 |
| **Grand total** | **58** | **17** | **17** | **92** |

Bốn TC gap (thêm vào file đã import, cùng style hiện có):

| TC | Path | File | Arrangement / action | Expected | Verify |
|---|---|---|---|---|---|
| `AD-TC12` | ED | `AdminControllerTest` | GET `/admin/users?page=0&size=10`; `getAllUsers(PageRequest.of(0,10))` trả `PageImpl` rỗng | 200, `success=true`, message "Thành công", `data.content=[]`, `data.totalElements=0` | `getAllUsers` gọi 1 lần; `auditLogService`/`orderService` no interactions |
| `CU-TC07` | EX | `CustomerControllerTest` | PUT `/customers/1/addresses/2` body hợp lệ; `updateAddress(1L,2L,any)` ném `ResourceNotFoundException("Address not found")` | 404, `success=false`, message ex, `data` không tồn tại | `updateAddress` gọi 1 lần; các method khác no interactions |
| `DR-TC11` | ED | `DriverControllerTest` | GET `/drivers/1/orders?page=0&size=10`; `getDeliveryHistory(1L,PageRequest.of(0,10))` trả `PageImpl` rỗng | 200, `success=true`, `data.content=[]`, `data.totalElements=0` | `getDeliveryHistory` gọi 1 lần |
| `OR-TC11` | EX | `OrderControllerTest` | PUT `/orders/42/status?status=CONFIRMED` + `.principal(authentication())`; `authService.getProfile(AUTH_EMAIL)` ném `ResourceNotFoundException("User not found")` | 404, `success=false`, message ex, `data` không tồn tại | `authService.getProfile` gọi 1 lần; `orderService` no interactions (fail-fast) |

Chi tiết hành vi từng TC gốc nằm trong chính file test đã import; file là nguồn case list, bảng trên
chỉ ánh xạ id → path. Không thiết kế lại hoặc đổi tên TC gốc.

### 11.4 Repository test-case matrix

Chung: `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = Replace.NONE)`,
`@ActiveProfiles("test")`, H2; dùng `TestEntityManager`/repository thật; `saveAndFlush` cho EX
constraint; set timestamp cố định cho test ordering bằng `JdbcTemplate` nếu bean có sẵn, nếu không
dùng `EntityManager.createNativeQuery(...)`; mỗi test rollback. Không mock.

**Giá trị và giới hạn (bắt buộc ghi trong handoff):**

- Repository test **có ý nghĩa dù không đổi production query**: Spring Data parse tên method/JPQL
  khi khởi tạo context nên sai property/query sẽ fail; test thực thi query trên schema H2 sinh từ
  entity, assert ordering/filter/pagination/aggregate; unique constraint do H2 DDL sinh từ
  annotation được kiểm chứng bằng `saveAndFlush`.
- **Giới hạn:** H2 không phải MySQL; không chứng minh dialect/collation/case-sensitivity,
  transaction isolation, concurrency hoặc hành vi `TEXT` đặc thù MySQL. Đây không phải integration
  test MySQL và không thay thế Testcontainers/MySQL thật.
- Feature này **không sửa query production**. Nếu test phát hiện bug, ghi "Known limitation" và đề
  xuất feature riêng; không sửa trong TEST-NON-SERVICE.
- Repository interface không có executable line nên không có gate JaCoCo; hành vi được đảm bảo bằng
  AC/TC.

`EX N/A` chỉ dùng khi repository không có unique constraint/exception contract; vi phạm FK do
JPA/H2 quản lý, không phải hợp đồng riêng của repository. Không tạo exception giả để đủ số lượng.
Các suite còn lại vẫn phải có đủ HP/ED/EX.

| Repository / test class | Method | HP | ED | EX |
|---|---|---|---|---|
| `UserRepositoryTest` | `findByEmail`, `findByPhone`, `existsByEmail`, `existsByPhone` | `TC-REPO-USER-HP-01` email; `HP-02` phone; `HP-03/04` exists true | `ED-01/02` unknown → empty; `ED-03/04` exists false | `EX-01` duplicate email; `EX-02` duplicate phone |
| `RoleRepositoryTest` | `findByName` | `TC-REPO-ROLE-HP-01` | `ED-01` unknown empty | `EX-01` duplicate name |
| `CustomerRepositoryTest` | `findByUserId` | `TC-REPO-CUS-HP-01` | `ED-01` unknown empty | `EX-01` duplicate `user_id` |
| `RefreshTokenRepositoryTest` | `findByTokenAndIsRevokedFalse`, `revokeAllByUserId` | `TC-REPO-RFT-HP-01` active token; `HP-02` revoke all của user | `ED-01` token revoked → empty; `ED-02` revoke user không có token → no-op | `EX-01` duplicate token |
| `DriverRepositoryTest` | `findByUserId`, `findByIsAvailableTrueAndStatus`, `findTop10ByOrderByTotalDeliveriesDesc` | `TC-REPO-DRV-HP-01/02/03` | `ED-01` user unknown; `ED-02` không match available/status; `ED-03` <10 bản ghi trả tất cả | `EX-01` duplicate `user_id` |
| `AddressRepositoryTest` | `findByCustomerIdOrderByIsDefaultDesc` | `TC-REPO-ADR-HP-01` default đứng trước | `ED-01` customer unknown → empty | `EX N/A` - không unique custom |
| `WalletRepositoryTest` | `findByDriverId` | `TC-REPO-WAL-HP-01` | `ED-01` unknown empty | `EX-01` duplicate `driver_id` |
| `TransactionRepositoryTest` | `findByWalletIdOrderByCreatedAtDesc` | `TC-REPO-TXN-HP-01` mới nhất trước, page | `ED-01` wallet unknown empty | `EX N/A` - không unique custom |
| `OrderRepositoryTest` | `findByOrderCode`, `findByCustomerIdOrderByCreatedAtDesc`, `findByDriverIdOrderByCreatedAtDesc`, `findByStatus(OrderStatus, Pageable)`, `findByStatus(OrderStatus)`, `countByStatus`, `countOrdersAfter`, `calculateRevenueAfter` | `TC-REPO-ORD-HP-01..08` | `ED-01..07`: unknown code/customer/driver/status; count 0; date tương lai 0; revenue không dòng = ZERO | `EX-01` duplicate `order_code` |
| `OrderHistoryRepositoryTest` | `findByOrderIdOrderByCreatedAtDesc` | `TC-REPO-ORH-HP-01` | `ED-01` order unknown empty | `EX N/A` - không unique custom |
| `PaymentRepositoryTest` | `findByOrderId` | `TC-REPO-PAY-HP-01` | `ED-01` unknown empty | `EX-01` duplicate `order_id` |
| `VoucherRepositoryTest` | `findByCode`, `findActiveVouchers` | `TC-REPO-VCH-HP-01/02` | `ED-01` code unknown; `ED-02` active query loại inactive/future/past/quota | `EX-01` duplicate `code` |
| `ReviewRepositoryTest` | `findByOrderId`, `findByDriverIdOrderByCreatedAtDesc`, `existsByOrderId`, `calculateAverageRatingByDriverId` | `TC-REPO-REV-HP-01..04` | `ED-01/02` unknown; `ED-03` exists false; `ED-04` avg null | `EX-01` duplicate `order_id` |
| `NotificationRepositoryTest` | `findByUserIdOrderByCreatedAtDesc`, `countByUserIdAndIsReadFalse` | `TC-REPO-NTF-HP-01/02` | `ED-01` unknown page; `ED-02` count 0 | `EX N/A` - không unique custom |
| `OtpCodeRepositoryTest` | `findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc` | `TC-REPO-OTP-HP-01` lấy mới nhất unused đúng purpose | `ED-01` none; `ED-02` bỏ qua used/khác purpose/cũ hơn | `EX N/A` - không unique custom |
| `LogRepositoryTest` | `findAllByOrderByCreatedAtDesc`, `findByUserIdOrderByCreatedAtDesc` | `TC-REPO-LOG-HP-01/02` | `ED-01` empty; `ED-02` user unknown | `EX N/A` - không unique custom |

Chi tiết bắt buộc cho các test khó:

- `OrderRepositoryTest.calculateRevenueAfter` (`TC-REPO-ORD-HP-08`): tạo 3 order: DELIVERED sau mốc,
  DELIVERED trước mốc, CANCELLED sau mốc; assert tổng chỉ gồm order DELIVERED sau mốc.
  `ED-07` không có order sau mốc → `BigDecimal.ZERO` (so sánh `compareTo`).
- `OrderRepositoryTest.countOrdersAfter` (`HP-07`/`ED-06`): biên `createdAt = startDate` được tính;
  trước mốc không tính.
- `VoucherRepositoryTest.findActiveVouchers` (`HP-02`/`ED-02`): 5 voucher: active trong window;
  inactive; start tương lai; end quá khứ; `usedCount == usageLimit`; assert chỉ active đầu tiên.
- `ReviewRepositoryTest.calculateAverageRatingByDriverId` (`HP-04`/`ED-04`): 2 review (4,5) → 4.5;
  driver không review → `null`.
- `RefreshTokenRepositoryTest.revokeAllByUserId` (`HP-02`): 2 token của user A + 1 token user B; gọi
  method; flush/clear; assert A revoked hết, B còn active; `ED-02` user không token → không lỗi.
- `OtpCodeRepositoryTest` (`HP-01`/`ED-02`): tạo OTP used, OTP khác purpose, OTP unused cũ hơn và
  OTP unused mới nhất; assert chọn OTP unused mới nhất đúng purpose.
- Ordering: set `created_at`/`updated_at` sau insert bằng `JdbcTemplate` hoặc native query qua
  `EntityManager`, rồi `entityManager.clear()` trước khi query; không dùng `Thread.sleep`.

### 11.5 Entity test-case matrix

Test class `entity/EntityDefaultsAndLifecycleTest.java` (cùng package `com.speed.delivery.entity`):
mỗi entity có 1 HP (default + callback) và 1 ED (giá trị non-default được giữ). `EX N/A` vì entity
POJO không có hợp đồng ném exception; vi phạm ràng buộc DB được test ở repository slice.

| Entity | Default cần assert | Callback | TC |
|---|---|---|---|
| `User` | `isActive=true`, `isVerified=false`, `roles` rỗng | `onCreate` set cả 2; `onUpdate` chỉ `updatedAt` | `TC-ENT-USER-HP-01`, `ED-01` |
| `Customer` | `loyaltyPoints=0`, `totalOrders=0`, `totalSpent=ZERO` | như trên | `TC-ENT-CUS-HP-01`, `ED-01` |
| `Driver` | `vehicleType="MOTORBIKE"`, `status=OFFLINE`, `isAvailable=false`, `rating=5.00`, totals 0 | như trên | `TC-ENT-DRV-HP-01`, `ED-01` |
| `Address` | `isDefault=false` | như trên | `TC-ENT-ADR-HP-01`, `ED-01` |
| `Order` | 6 trường tiền = ZERO; `status=PENDING`; `deliveryType=INSTANT` | như trên | `TC-ENT-ORD-HP-01`, `ED-01` |
| `OrderHistory` | không default | `onCreate` chỉ `createdAt` | `TC-ENT-ORH-HP-01`, `ED-01` |
| `Payment` | `paymentMethod=CASH`, `paymentStatus=PENDING` | như trên | `TC-ENT-PAY-HP-01`, `ED-01` |
| `Transaction` | không default | `onCreate` chỉ `createdAt` | `TC-ENT-TXN-HP-01`, `ED-01` |
| `Wallet` | `balance=ZERO` | như trên | `TC-ENT-WAL-HP-01`, `ED-01` |
| `Voucher` | `discountType=PERCENTAGE`, `minOrderValue=ZERO`, `usageLimit=100`, `usedCount=0`, `isActive=true` | như trên | `TC-ENT-VCH-HP-01`, `ED-01` |
| `Review` | không default | `onCreate` chỉ `createdAt` | `TC-ENT-REV-HP-01`, `ED-01` |
| `Notification` | `type=SYSTEM`, `isRead=false` | `onCreate` chỉ `createdAt` | `TC-ENT-NTF-HP-01`, `ED-01` |
| `OtpCode` | `purpose="PASSWORD_RESET"`, `isUsed=false` | `onCreate` chỉ `createdAt` | `TC-ENT-OTP-HP-01`, `ED-01` |
| `RefreshToken` | `isRevoked=false` | `onCreate` chỉ `createdAt` | `TC-ENT-RFT-HP-01`, `ED-01` |
| `Role` | không default | `onCreate` chỉ `createdAt` | `TC-ENT-ROL-HP-01`, `ED-01` |
| `Log` | không default | `onCreate` chỉ `createdAt` | `TC-ENT-LOG-HP-01`, `ED-01` |

Cách test callback tất định:

- `onCreate`: set `createdAt`/`updatedAt` = `LocalDateTime.of(2000,1,1,0,0)` trước khi gọi; gọi
  `onCreate()`; assert cả hai được thay bằng thời gian hiện tại (không null, không bằng mốc cũ).
- `onUpdate`: set `createdAt` = mốc cũ, `updatedAt` = mốc cũ; gọi `onUpdate()`; assert `createdAt`
  giữ nguyên, `updatedAt` đổi.
- ED: set `status`, `isActive`, `balance`... khác default trước callback; assert không bị đổi.

### 11.6 Config, exception, DTO, filter matrices

**Quy tắc EX:** mỗi suite có HP và ED; EX bắt buộc khi SUT có exception contract. Các suite sau ghi
`EX N/A` với lý do:

| Suite | Lý do `EX N/A` |
|---|---|
| `AddressRepositoryTest`, `TransactionRepositoryTest`, `OrderHistoryRepositoryTest`, `NotificationRepositoryTest`, `OtpCodeRepositoryTest`, `LogRepositoryTest` | Repository không có unique constraint/exception contract; ED phủ no-match |
| `EntityDefaultsAndLifecycleTest` | Entity POJO không ném exception; DB constraint test ở repository slice |
| `RequestValidationTest` | Validator trả `ConstraintViolation`, không ném |
| `ResponseSerializationTest`, `ApiResponseTest` | DTO/factory không có exception contract; kiểu hợp lệ serialize không ném |
| `SecurityConfigTest`, `SwaggerConfigTest` | Bean/metadata method không có domain exception contract |
| `DomainExceptionTest` | SUT là exception; ED null message |

Không tạo exception giả để đủ số lượng.

#### 11.6.1 `SecurityConfigTest` (`config/SecurityConfigTest.java`)

| TC | Path | Expected |
|---|---|---|
| `TC-CFG-SEC-HP-01` | `passwordEncoder().encode("Secret123")` | BCrypt hash; `matches` true; sai password false |
| `TC-CFG-SEC-HP-02` | `corsConfigurationSource()` với `allowedOrigins="http://a,http://b"` | origins 2; methods đủ 6; headers `*`; credentials true; maxAge 3600 |
| `TC-CFG-SEC-HP-03` | `authenticationManager(mockConfig)` | trả đúng `AuthenticationManager` của config; verify delegation |
| `TC-CFG-SEC-ED-01` | origin đơn `"http://a"` | list 1 origin |

Dùng `ReflectionTestUtils.setField(config, "allowedOrigins", ...)` cho property `@Value`; constructor
nhận mock `JwtAuthenticationFilter`. Không test `filterChain` trực tiếp; xem 11.6.2. `EX N/A` theo
bảng trên.

#### 11.6.2 `SecurityConfigWebTest` (`config/SecurityConfigWebTest.java`)

Probe controller lồng trong test (static nested `@RestController`) với các endpoint `/auth/ping`,
`/admin/probe`, `/drivers/probe`, `/customers/probe`, `/orders/probe` (GET và POST),
`/swagger-ui/probe`, `/v3/api-docs/probe`, `/swagger-ui.html`.

Cấu hình bắt buộc:

```java
@WebMvcTest(
    controllers = SecurityConfigWebTest.ProbeController.class,
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class))
@Import({SecurityConfig.class, JwtAuthenticationFilter.class,
         SecurityConfigWebTest.ProbeController.class})
@ActiveProfiles("test")
```

- `@Import(ProbeController.class)` là **bắt buộc**: nested controller không được `@WebMvcTest(
  controllers = ...)` một mình đăng ký (đã kiểm chứng bằng probe của reviewer: 404/500 nếu thiếu
  `@Import`).
- `excludeFilters` loại `JwtAuthenticationFilter` khỏi component scan để tránh hai bean cùng kiểu
  (một từ scan, một từ `@Import`).
- `@MockitoBean JwtTokenProvider`, `@MockitoBean CustomUserDetailsService`.
- `@ActiveProfiles("test")` cung cấp `app.cors.allowed-origins`.
- Smoke test đầu tiên: `GET /auth/ping` không auth trả 200; nếu fail, dừng và sửa cách đăng ký
  probe trước khi viết các TC còn lại.
- Dùng servlet-relative path (không thêm tiền tố `/api`); nếu context path của profile test được
  áp dụng, dùng `.contextPath("/api")` và request `/api/...`.

| TC | Request | Expected |
|---|---|---|
| `TC-CFG-WEB-HP-01` | GET `/auth/ping` không auth | 200 |
| `TC-CFG-WEB-HP-02` | GET `/swagger-ui/probe` không auth | 200 |
| `TC-CFG-WEB-HP-03` | GET `/v3/api-docs/probe` không auth | 200 |
| `TC-CFG-WEB-HP-04` | GET `/swagger-ui.html` không auth | 200 |
| `TC-CFG-WEB-HP-05` | OPTIONS `/admin/probe` + `Origin` allowed + `Access-Control-Request-Method: GET` | 200, có CORS header |
| `TC-CFG-WEB-HP-06` | GET `/admin/probe` với `ROLE_ADMIN` | 200 |
| `TC-CFG-WEB-HP-07` | GET `/drivers/probe` với `ROLE_DRIVER` | 200 |
| `TC-CFG-WEB-HP-08` | GET `/customers/probe` với `ROLE_CUSTOMER` | 200 |
| `TC-CFG-WEB-HP-09` | POST `/orders/probe` với user authenticated, không CSRF | 200 (CSRF disabled) |
| `TC-CFG-WEB-HP-10` | GET `/drivers/probe` + `Authorization: Bearer valid`; provider/userDetails mock trả `ROLE_DRIVER` | 200; `request.getSession(false) == null` (STATELESS) |
| `TC-CFG-WEB-ED-01` | GET `/admin/probe` không auth | 403 (characterization) |
| `TC-CFG-WEB-ED-02` | GET `/admin/probe` với `ROLE_CUSTOMER` | 403 |
| `TC-CFG-WEB-ED-03` | GET `/drivers/probe` với `ROLE_ADMIN` | 403 |
| `TC-CFG-WEB-ED-04` | GET `/auth/ping` với Origin không allowed | 403 |
| `TC-CFG-WEB-ED-05` | GET `/orders/probe` không auth | 403 (characterization) |
| `TC-CFG-WEB-EX-01` | GET `/admin/probe` với Bearer token invalid | 403, filter nuốt lỗi, không 500 |

#### 11.6.3 `SwaggerConfigTest` (`config/SwaggerConfigTest.java`)

| TC | Expected |
|---|---|
| `TC-CFG-SWG-HP-01` | `speedOpenAPI().getInfo()` title "Speed Delivery API", version "1.0.0", description/contact đúng |
| `TC-CFG-SWG-HP-02` | security requirement "Bearer Authentication"; scheme HTTP/bearer/JWT |
| `TC-CFG-SWG-ED-01` | Không có scheme/requirement thừa: `components.getSecuritySchemes()` có đúng 1 entry "Bearer Authentication"; `getSecurity()` có đúng 1 requirement |

`EX N/A` theo bảng trên; ED-01 là biên "chỉ một scheme/requirement" để bắt cấu hình security thừa.

#### 11.6.4 `DomainExceptionTest` (`exception/DomainExceptionTest.java`)

| TC | Expected |
|---|---|
| `TC-EXC-DOM-HP-01` | `BadRequestException("m")` message "m"; `@ResponseStatus` 400 |
| `TC-EXC-DOM-HP-02` | `ResourceNotFoundException("m")` message "m"; `@ResponseStatus` 404 |
| `TC-EXC-DOM-HP-03` | `ResourceNotFoundException("User","id",1L)` message `User không tìm thấy với id: '1'` |
| `TC-EXC-DOM-HP-04` | `DuplicateResourceException` message; `@ResponseStatus` 409 |
| `TC-EXC-DOM-HP-05` | `UnauthorizedException` message; `@ResponseStatus` 401 |
| `TC-EXC-DOM-HP-06` | `VoucherExpiredException("m")` message "m"; không có `@ResponseStatus` |
| `TC-EXC-DOM-HP-07` | `PaymentFailedException("m")` message "m"; không có `@ResponseStatus` |
| `TC-EXC-DOM-ED-01` | constructor với message null → `getMessage()` null (không ném) |

`EX N/A` theo bảng trên.

#### 11.6.5 `GlobalExceptionHandlerTest` (`exception/GlobalExceptionHandlerTest.java`)

| TC | Input | Expected |
|---|---|---|
| `TC-EXC-HND-HP-01` | `ResourceNotFoundException("x")` | 404, success false, message "x" |
| `TC-EXC-HND-HP-02` | `DuplicateResourceException("x")` | 409 |
| `TC-EXC-HND-HP-03` | `BadRequestException("x")` | 400 |
| `TC-EXC-HND-HP-04` | `UnauthorizedException("x")` | 401 |
| `TC-EXC-HND-HP-05` | `BadCredentialsException("secret")` | 401, message cố định, không chứa "secret" |
| `TC-EXC-HND-HP-06` | `AccessDeniedException("secret")` | 403, message cố định |
| `TC-EXC-HND-HP-07` | `PaymentFailedException("x")` | 402 |
| `TC-EXC-HND-HP-08` | `VoucherExpiredException("x")` | 400 |
| `TC-EXC-HND-ED-01` | `MethodArgumentNotValidException` với 2 field error | 400, `errors` 2 entry đúng field/message |
| `TC-EXC-HND-EX-01` | `IllegalStateException("secret")` | 500, success false, message cố định, không chứa "secret" |

#### 11.6.6 `RequestValidationTest` (`dto/request/RequestValidationTest.java`)

Dùng một `Validator` tạo trong `@BeforeEach` bằng
`Validation.buildDefaultValidatorFactory().getValidator()`. Mỗi DTO có 1 HP (không violation) và
các ED theo §6.5; assert `ConstraintViolation.getMessage()` chính xác. Mỗi TC kiểm tra một
constraint; các giá trị biên của cùng một constraint có thể nằm trong cùng TC.

| DTO | TC HP | TC ED |
|---|---|---|
| `AddressRequest` | `TC-DTO-REQ-ADR-HP-01` | `ED-01` contactName blank; `ED-02` contactPhone blank; `ED-03` addressLine blank; `ED-04` contactName whitespace |
| `ChangePasswordRequest` | `TC-DTO-REQ-CHP-HP-01` | `ED-01` currentPassword blank; `ED-02` newPassword blank; `ED-03` newPassword 5; `ED-04` newPassword 101 |
| `CreateOrderRequest` | `TC-DTO-REQ-COR-HP-01` | `ED-01..07` từng required field blank; `ED-08` packageWeight âm; `ED-09` packageWeight = 0 hợp lệ (boundary) |
| `LoginRequest` | `TC-DTO-REQ-LGN-HP-01` | `ED-01` email blank; `ED-02` email sai; `ED-03` password blank; `ED-04` password 5 |
| `RefreshTokenRequest` | `TC-DTO-REQ-RFT-HP-01` | `ED-01` blank |
| `RegisterRequest` | `TC-DTO-REQ-REG-HP-01` | `ED-01` email blank; `ED-02` email sai; `ED-03` password blank; `ED-04` password 5; `ED-05` password 101; `ED-06` fullName blank; `ED-07` fullName 1; `ED-08` fullName 101; `ED-09` phone blank; `ED-10` phone sai; `ED-11` role blank |
| `UpdateProfileRequest` | `TC-DTO-REQ-UPD-HP-01` | `ED-01` fullName 1; `ED-02` fullName 101; `ED-03` fullName 2/100 hợp lệ (boundary) |
| `VoucherRequest` | `TC-DTO-REQ-VCH-HP-01` | `ED-01` code blank; `ED-02` discountType blank; `ED-03` discountValue null; `ED-04` discountValue 0; `ED-05` discountValue âm; `ED-06` startDate null; `ED-07` endDate null |

`EX N/A` theo bảng trên.

#### 11.6.7 `RequestDeserializationTest` (`dto/request/RequestDeserializationTest.java`)

Dùng `TestObjectMapper` (§9.1) có `JavaTimeModule` để `scheduledTime`/`startDate` được xử lý như
`LocalDateTime`; nếu dùng `ObjectMapper` trần, lỗi có thể là `InvalidDefinitionException` thay vì
`InvalidFormatException` và test sẽ không kiểm chứng đúng hợp đồng JSON.

| TC | Path | Input | Expected |
|---|---|---|---|
| `TC-DTO-DES-COR-HP-01` | HP | JSON hợp lệ có `scheduledTime` ISO và `packageWeight=2.5` | parse đúng giá trị |
| `TC-DTO-DES-VCH-HP-01` | HP | JSON hợp lệ có `startDate`/`endDate` ISO | parse đúng giá trị |
| `TC-DTO-DES-COR-ED-01` | ED | JSON bỏ `scheduledTime` | field null, không lỗi |
| `TC-DTO-DES-COR-EX-01` | EX | JSON `scheduledTime="not-a-date"` | `JsonProcessingException` |
| `TC-DTO-DES-COR-EX-02` | EX | JSON `packageWeight="abc"` | `InvalidFormatException`/`JsonProcessingException` |
| `TC-DTO-DES-VCH-EX-01` | EX | JSON `startDate="not-a-date"` | `JsonProcessingException` |

#### 11.6.8 `ResponseSerializationTest` (`dto/response/ResponseSerializationTest.java`)

Mỗi response DTO (trừ `ApiResponse`) có 1 test HP: build đủ field, serialize bằng `TestObjectMapper`
có `JavaTimeModule` và **tắt** `SerializationFeature.WRITE_DATES_AS_TIMESTAMPS` (nếu không
`LocalDateTime` sẽ thành mảng số), assert tên field camelCase và giá trị; deserialize lại, assert
field bằng nhau. Các TC: `TC-DTO-RES-ADR-HP-01`, `TC-DTO-RES-DRV-HP-01`, `TC-DTO-RES-DASH-HP-01`,
`TC-DTO-RES-JWT-HP-01`, `TC-DTO-RES-LOG-HP-01`, `TC-DTO-RES-NTF-HP-01`,
`TC-DTO-RES-ORH-HP-01`, `TC-DTO-RES-ORD-HP-01`, `TC-DTO-RES-REV-HP-01`,
`TC-DTO-RES-TXN-HP-01`, `TC-DTO-RES-USER-HP-01`, `TC-DTO-RES-VCH-HP-01`,
`TC-DTO-RES-WAL-HP-01`.

Thêm `TC-DTO-RES-ORD-ED-01`: `OrderResponse` với optional field null → JSON có key với giá trị
null (không có `@JsonInclude(NON_NULL)` trên response DTO) và round-trip giữ null.

Riêng `OrderHistoryResponse.createdAt` và `UserResponse.createdAt` là `String`, assert nguyên chuỗi.
Các `LocalDateTime` assert chuỗi ISO `yyyy-MM-dd'T'HH:mm:ss` (ví dụ `2026-01-02T03:04:05`), không
phải số epoch. Field Boolean wrapper assert tên `isActive`/`isVerified`/`isAvailable`/`isDefault`/
`isRead`. `EX N/A` theo bảng trên.

#### 11.6.9 `ApiResponseTest` (`dto/response/ApiResponseTest.java`)

Dùng `TestObjectMapper` cấu hình giống §11.6.8 (`JavaTimeModule`, tắt
`WRITE_DATES_AS_TIMESTAMPS`) để assert `timestamp` là chuỗi ISO.

| TC | Expected |
|---|---|
| `TC-DTO-API-HP-01` | `success(data)` → success true, message "Thành công", data, timestamp non-null |
| `TC-DTO-API-HP-02` | `success(message,data)` → message/data đúng |
| `TC-DTO-API-HP-03` | `success(message)` → data null |
| `TC-DTO-API-HP-04` | `error(message)` → success false, message, data null |
| `TC-DTO-API-HP-05` | `validationError(map)` → success false, message "Dữ liệu không hợp lệ", errors map |
| `TC-DTO-API-ED-01` | Serialize response có data/errors null → JSON không có key `data`/`errors`; có `timestamp` dạng string |

`EX N/A` theo bảng trên.

#### 11.6.10 `JwtAuthenticationFilterTest` (`security/JwtAuthenticationFilterTest.java`)

Import nguyên từ TEST-WEB. Gọi `doFilter(request, response, chain)` (public của
`OncePerRequestFilter`); dùng `MockHttpServletRequest`/`MockHttpServletResponse` thật;
`@Mock` `JwtTokenProvider`, `CustomUserDetailsService`, `FilterChain`; `@BeforeEach`/`@AfterEach`
gọi `SecurityContextHolder.clearContext()`. Không dùng `mockStatic`.

| TC | Path | Arrangement | Expected / verify |
|---|---|---|---|
| `JWT-F-TC01` | HP | Header `Bearer valid`; `validateToken=true`; email `user@speed.vn`; `UserDetails` role ADMIN | Context có auth principal userDetails, credentials null, authorities đúng; details non-null; chain gọi 1 lần; verify provider/service |
| `JWT-F-TC02` | ED | Không header | `validateToken/getEmail/loadUser` never; context null; chain 1 lần |
| `JWT-F-TC03` | ED | Header `"Token valid"` | Không gọi provider; chain 1 lần |
| `JWT-F-TC04` | ED | Header `"Bearer "` | Không gọi provider; chain 1 lần |
| `JWT-F-TC05` | ED | `Bearer invalid-token`, `validateToken=false` | `getEmail/loadUser` never; context null; chain 1 lần |
| `JWT-F-TC06` | EX | `validateToken` ném `RuntimeException` | Filter nuốt; context null; chain 1 lần; không ném |
| `JWT-F-TC07` | EX | `getEmailFromToken` ném `RuntimeException` | Filter nuốt; context null; chain 1 lần |
| `JWT-F-TC08` | EX | `loadUserByUsername` ném `UsernameNotFoundException` | Filter nuốt; context null; chain 1 lần |

### 11.7 Coverage gate changes (`pom.xml` + `lombok.config`)

#### 11.7.1 `speed-backend/lombok.config`

```properties
config.stopBubbling = true
lombok.addLombokGeneratedAnnotation = true
```

Mục đích: JaCoCo 0.8.12 bỏ qua method/class do Lombok sinh (getter/setter/builder/equals/hashCode/
toString) khi có `@lombok.Generated`; nhờ đó gate entity/DTO chỉ đo logic viết tay (callback,
factory method), không đo boilerplate.

#### 11.7.2 `pom.xml` - giữ nguyên rule service, thêm rule mới

Trong execution `jacoco:check` hiện có, giữ nguyên rule 12 service `*ServiceImpl` (90% line) và
thêm:

```xml
<rule>
    <element>CLASS</element>
    <includes>
        <include>*Controller</include>
        <include>*JwtAuthenticationFilter</include>
        <include>*SecurityConfig</include>
        <include>*SwaggerConfig</include>
        <include>*GlobalExceptionHandler</include>
        <include>*ApiResponse</include>
        <include>com.speed.delivery.entity.*</include>
        <include>com.speed.delivery.exception.*</include>
    </includes>
    <limits>
        <limit>
            <counter>LINE</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.90</minimum>
        </limit>
    </limits>
</rule>

<rule>
    <element>PACKAGE</element>
    <includes>
        <include>com.speed.delivery.dto.request</include>
    </includes>
    <limits>
        <limit>
            <counter>LINE</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.90</minimum>
        </limit>
    </limits>
</rule>

<rule>
    <element>PACKAGE</element>
    <includes>
        <include>com.speed.delivery.dto.response</include>
    </includes>
    <limits>
        <limit>
            <counter>LINE</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.90</minimum>
        </limit>
    </limits>
</rule>
```

Ghi chú:

- **Không dùng `<element>BUNDLE</element>` cho DTO.** JaCoCo `BundleChecker` áp dụng `includes` của
  rule BUNDLE lên tên bundle (ví dụ `speed-delivery`), không lên tên class/package; rule BUNDLE với
  includes `com.speed.delivery.dto.*` sẽ bị bỏ qua. Rule PACKAGE so khớp tên package dạng dotted
  (`com.speed.delivery.dto.request`) và được enforce.
- Rule PACKAGE DTO có thể pass với tổng 0 dòng nếu Lombok filter loại hết code generated; đó là
  guard chống hồi quy cho logic viết tay sau này, không phải bằng chứng DTO có logic. Handoff ghi
  covered/total thực tế của từng package.
- Rule CLASS cho entity/exception dùng tên dotted với `*`; `*Controller` khớp
  `com.speed.delivery.controller.AuthController`, ...
- Repository interface không có executable line; hành vi được đảm bảo bằng AC/TC, không bằng gate.
- Không thêm `excludes` cho controller/entity; nếu một lớp không đạt, phải bổ sung test hoặc chứng
  minh bằng báo cáo rằng chỉ còn code generated chưa được filter (khi đó sửa `lombok.config`).
- Cập nhật comment trong `pom.xml` (dòng 177-182) vì comment cũ nói controller/entity nằm ngoài
  phạm vi unit test.

#### 11.7.3 Ngưỡng

| Nhóm | Ngưỡng | Ghi chú |
|---|---|---|
| 12 service impl thuộc gate hiện có | ≥90% line mỗi lớp | Không được giảm |
| 9 controller | ≥90% line mỗi lớp | Mọi endpoint phải được gọi |
| `JwtAuthenticationFilter` | ≥90% line | Gồm catch path |
| `SecurityConfig`, `SwaggerConfig` | ≥90% line mỗi lớp | Bean method + rule |
| `GlobalExceptionHandler`, 6 exception | ≥90% line mỗi lớp | Constructor + handler |
| `ApiResponse` | ≥90% line | Factory method |
| 16 entity | ≥90% line mỗi lớp | Chỉ callback sau Lombok filter |
| Package `com.speed.delivery.dto.request` | ≥90% line (PACKAGE) | 8 request DTO |
| Package `com.speed.delivery.dto.response` | ≥90% line (PACKAGE) | 14 response DTO gồm `ApiResponse` |
| 16 repository | Không gate line | Interface không có code; test hành vi |

### 11.8 Cập nhật hợp đồng `GEMINI.md` trong feature này

Đây là thay đổi **bắt buộc trong feature**, không phải follow-up. Thực hiện tối thiểu:

1. Đổi gate ở mục Gates từ `mvn -q verify` thành `mvn -q clean verify`; cập nhật câu mô tả
   `verify` để nói `clean` là bắt buộc (tránh `jacoco.exec`/report cũ).
2. Xóa **toàn bộ đoạn hai câu** "The thesis experiment lives at the service layer only." và
   "Controllers, entities and repositories are not unit-test targets here."; thay bằng nội dung
   dưới đây (hoặc tương đương, giữ đủ ý).
3. Thay bullet "A unit test is pure Mockito..." bằng câu mới nói rõ pure Mockito chỉ áp dụng cho
   12 service impl và `JwtAuthenticationFilter`; exception/DTO/config là direct JUnit.
4. Thay bullet "Every suite covers three paths..." bằng quy tắc HP/ED/EX mới có `EX N/A` kèm lý do
   bằng văn bản và cấm exception giả.
5. Thêm quy tắc controller dùng standalone MVC + `.principal(...)`, không `addFilters = false` với
   `user()`; security rule test một lần ở `SecurityConfigWebTest`.
6. Thêm quy tắc `@DataJpaTest` + `@AutoConfigureTestDatabase(replace = Replace.NONE)` + H2; cấm
   `@Commit`/`@Rollback(false)`; cấm `@DirtiesContext` trừ khi có lý do trong handoff.
7. Thêm quy tắc DTO gate bằng PACKAGE (`com.speed.delivery.dto.request`,
   `com.speed.delivery.dto.response`), repository không gate line.
8. Ghi TEST-WEB (tip `369ab5a`) đã được tiếp nhận; không tạo controller/filter suite trùng.
9. Giữ quy tắc: không `mockStatic`/`mockConstruction`; không mock SUT/entity/DTO/value object/
   builder; clear `SecurityContextHolder` sau mỗi filter test; handoff ghi command, thời gian, số
   test, coverage; `target/` không commit; bằng chứng nếu commit thì ở `bang_chung_so_lieu/` trong
   commit evidence riêng.

Nội dung thay thế cho đoạn hai câu:

```markdown
The core Mocking experiment remains pure Mockito at the service layer. Under the human-approved
TEST-NON-SERVICE extension, the test scope also covers controllers, repositories, entities,
config, exceptions, DTOs and `JwtAuthenticationFilter`, each with its layer-appropriate technique.
The 11 files imported from `feature/TEST-WEB` (tip `369ab5a`) are the controller and JWT-filter
baseline; do not create duplicate controller or filter suites.

- A pure unit test in the Mocking experiment is Mockito-only: the 12 in-scope service impls and
  `JwtAuthenticationFilter`; exception/DTO/config tests are direct JUnit/AssertJ and are not
  Mockito tests.
- Standalone MVC (controller contract): `MockMvcBuilders.standaloneSetup`, real controller,
  `GlobalExceptionHandler`, Jakarta validation and `PageableHandlerMethodArgumentResolver`;
  service interfaces mocked with `@Mock`. Authentication arguments use
  `.principal(new UsernamePasswordAuthenticationToken(...))`; never combine
  `addFilters = false` with `SecurityMockMvcRequestPostProcessors.user(...)`.
- MVC slice (security rules): `@WebMvcTest` + `@Import(SecurityConfig.class,
  JwtAuthenticationFilter.class, ProbeController.class)`; security dependencies mocked with
  `@MockitoBean`.
- JPA slice (repository queries): `@DataJpaTest` + H2, real repositories/entities, no mocks;
  `@AutoConfigureTestDatabase(replace = Replace.NONE)` with the `test` profile.
- Direct JUnit/AssertJ (no Spring context): exception classes and `GlobalExceptionHandler`,
  `SwaggerConfig`, `SecurityConfig` bean methods, DTO validation with Jakarta `Validator`, and
  DTO JSON with Jackson `ObjectMapper`. These are not Mockito tests.
- Entity lifecycle: direct JUnit in the entity package for `@PrePersist`/`@PreUpdate`.

Every suite covers HP and ED; EX is required when the SUT has an exception contract. `EX N/A`
is allowed only with a written justification in the spec that the SUT has no exception contract
(entity POJOs, DTO validation/JSON, repositories without a unique constraint, config bean
methods). Fake exceptions to satisfy a count are forbidden. The `TEST-NON-SERVICE` spec is the
source of truth for the current scope.

No new `@SpringBootTest` outside the existing exempt `demo/` comparison tests. Only H2 may be
used; never MySQL, network or filesystem. Pure-unit metrics and slice metrics are reported
separately in the thesis. DTO packages are gated by JaCoCo `PACKAGE` rules; repository interfaces
have no executable lines and no line gate.
```

### 11.9 Command và bằng chứng

Chạy từ `speed-backend/`:

```powershell
mvn -q clean verify
```

- `clean` bắt buộc để tránh `jacoco.exec`/report cũ.
- Test controller + filter đã import: `mvn -q -Dtest="*ControllerTest,JwtAuthenticationFilterTest" test`.
- Test một lớp: `mvn -q -Dtest=<ClassName> test`.
- Test một package: `mvn -q -Dtest="com.speed.delivery.repository.*Test" test`.
- Báo cáo: `target/site/jacoco/index.html`, `target/site/jacoco/jacoco.csv`.
- Surefire: `target/surefire-reports/*.txt`.

Bằng chứng cần ghi vào `docs/handoff/TEST-NON-SERVICE.md`:

1. Command `mvn -q clean verify` và kết quả (BUILD SUCCESS/FAILURE).
2. Tổng số test, failures, errors, skipped, thời gian.
3. Số test theo tầng: unit Mockito, standalone MVC, MVC slice, JPA slice, direct JUnit.
4. Coverage từng lớp trong §11.7.3 (LINE covered/total, %), gồm hai package DTO.
5. Xác nhận 12 service impl vẫn ≥90%.
6. Danh sách TC id mới theo file test và mapping endpoint → HP TC.
7. Commit nguồn TEST-WEB `369ab5a`; xác nhận `git diff --stat 30d8e24 main -- speed-backend/src/main speed-backend/pom.xml` rỗng.
8. Ghi chú các "Known limitations" ở §3.2 nếu có test characterization.
9. Giới hạn repository test (H2 ≠ MySQL) theo §11.4.

Không commit `target/`; không commit log. Nếu lưu bằng chứng dưới `bang_chung_so_lieu/`, đó là
commit evidence riêng, không nằm trong feature commit.

### 11.10 Definition of done

- Tất cả file test trong §3.1 tồn tại, đúng package, chạy pass.
- `mvn -q clean verify` pass, không có test flaky khi chạy lại.
- 11 file TEST-WEB được import; 4 TC gap tồn tại; không có suite controller/filter trùng.
- Không còn test class nào của feature cũ bị sửa/xóa ngoài việc thêm 4 TC gap.
- `pom.xml`, `lombok.config`, `GEMINI.md` được cập nhật đúng §11.7/§11.8.
- `git diff` không có thay đổi production ngoài phạm vi cho phép.
- Handoff có đủ bằng chứng §11.9.

## 12. Open questions and assumptions

### 12.1 Assumptions

- Yêu cầu của con người trong prompt là phê duyệt đủ thẩm quyền cho việc mở rộng phạm vi; không có
  tracker riêng. Feature id `TEST-NON-SERVICE`, branch `feature/TEST-NON-SERVICE` từ `main`.
- **TEST-WEB được coi là superseded/absorbed bởi TEST-NON-SERVICE.** 11 file test của TEST-WEB
  (tip `369ab5a`) được import làm điểm xuất phát; 4 TC gap được thêm; không merge TEST-WEB riêng,
  không tạo FQCN trùng. Tài liệu/review của TEST-WEB chỉ là lịch sử, không sửa.
- **Re-verify trên `main`:** `git diff --stat 30d8e24 main -- speed-backend/src/main
  speed-backend/pom.xml` rỗng, nên 11 file TEST-WEB được viết trên cùng production code hiện tại.
  Nếu `main` tiến thêm trước khi phát triển, developer phải chạy lại kiểm tra này và ghi kết quả
  vào handoff; nếu production đổi, đánh giá lại test trước khi import.
- **Gap đã xác định:** 3 suite controller thiếu một path (Admin thiếu ED, Customer thiếu EX, Driver
  thiếu ED) và Order thiếu EX fail-fast khi `authService.getProfile` lỗi. Bốn TC gap là phần bổ
  sung duy nhất vào file TEST-WEB; nếu phát hiện gap khác, chỉ thêm khi nằm trong phạm vi spec và
  ghi rõ, không đổi TC gốc.
- H2 in-memory là đại diện chấp nhận được cho MySQL ở tầng repository/entity; không có hành vi
  MySQL-specific nào cần kiểm thử trong feature này. Giới hạn được ghi trong §11.4 và handoff.
- 90% line là ngưỡng chuẩn của dự án; không hạ ngưỡng service.
- `lombok.config` là thay đổi build/test infrastructure được phép; nếu reviewer từ chối, phải
  điều chỉnh spec và gate trước khi phát triển, không được âm thầm bỏ gate.
- `@MockitoBean` có sẵn trong Spring Boot 3.4.1/Spring Framework 6.2; `@MockBean` không dùng.
- `@WebMvcTest` + nested `ProbeController` cần `@Import(ProbeController.class)`; đây là cơ chế đã
  được reviewer kiểm chứng. Smoke test `GET /auth/ping` phải pass trước khi viết các TC còn lại.
- Các test cũ (`demo/`, service, security) giữ nguyên và vẫn chạy trong `verify`; `demo/` được miễn
  trừ isolation theo GEMINI.
- Frontend không nằm trong phạm vi vì không có test runner và thực nghiệm Mocking là backend-only.
- Thời gian chạy ≤5 phút là ngưỡng hợp lý cho máy tham chiếu; nếu vượt, ghi số thực tế và đề xuất
  tối ưu, không cắt test.
- `EX N/A` cho 6 repository không unique, entity suite, validation/serialization suite và config
  bean suite được chấp nhận theo bảng §11.6; đây là lý do bằng văn bản, không phải bỏ qua quy tắc.
- Nếu DTO package không còn dòng thực thi sau Lombok filter, rule PACKAGE pass với tổng 0 dòng;
  handoff phải ghi rõ đây là guard chống hồi quy, không phải bằng chứng logic DTO.

### 12.2 Open questions (không blocking)

- Có nên đổi 403 → 401 cho request chưa auth trong một feature sau? Hiện chỉ characterization.
- Có nên validate `discountType`/query param ở controller để trả 400 thay vì 500? Feature sau.
- Có nên chuyển DTO sang record? Không trong feature này.
- Có nên dùng Testcontainers MySQL cho repository? Không trong feature này; H2 đã đủ và có sẵn.

## 13. Traceability

| FR | AC | Lớp / file mục tiêu |
|---|---|---|
| FR-1 | AC-1 | `skill_agent/GEMINI.md` mục 1; spec này |
| FR-2 | AC-3, AC-4 | 9 controller trong `controller/`; 4 TC gap |
| FR-3 | AC-6..AC-11 | 16 interface trong `repository/` |
| FR-4 | AC-12 | 16 entity trong `entity/` |
| FR-5 | AC-13..AC-15 | `config/SecurityConfig`, `config/SwaggerConfig` |
| FR-6 | AC-16, AC-17 | 6 exception trong `exception/` + `GlobalExceptionHandler` |
| FR-7 | AC-18..AC-20 | 8 request DTO, 14 response DTO (gồm `ApiResponse`) |
| FR-8 | AC-5 | `security/JwtAuthenticationFilter` (import TEST-WEB) |
| FR-9 | AC-21, AC-22 | `speed-backend/pom.xml`, `speed-backend/lombok.config` |
| FR-10 | AC-23 | Tất cả test mới + test support |
| FR-11 | AC-24 | `mvn -q clean verify`; handoff |
| FR-12 | AC-25 | `git diff` production; Known limitations |
| FR-13 | AC-2 | 11 file TEST-WEB tại `369ab5a`; branch history |
