# CHƯƠNG 3. TRIỂN KHAI THỰC NGHIỆM ỨNG DỤNG MOCKING

> **Ghi chú nguồn dữ liệu.** Toàn bộ số đo trong chương này lấy từ các tệp bằng chứng thô trong `bang_chung_so_lieu/`. Lần đo hiện hành: `run_524_toan_bo.log` và `jacoco_do_bao_phu_524.csv` — ngày 27/10/2026.

## 3.1. Đối tượng thực nghiệm

### 3.1.1. Giới thiệu ứng dụng Speed Delivery

Speed Delivery là hệ thống giao hàng nhanh, xây dựng trên Spring Boot 3.4.1 / Java 21 theo kiến trúc phân tầng **Controller → Service → Repository → Entity**. Hệ thống phục vụ ba nhóm người dùng: khách hàng, tài xế và quản trị viên, với các chức năng chính gồm đặt đơn, gán tài xế, thanh toán, voucher và đánh giá.

Quy mô mã nguồn (liệt kê từ `speed-backend/src/main/java`):

| Thành phần | Số lượng |
|---|---:|
| REST Controller | 9 |
| Service interface / implementation | 18 / 18 |
| Repository (JPA) | 16 |
| Entity | 16 |
| Enum | 9 |
| Exception | 7 |
| DTO (request + response) | 22 |

### 3.1.2. Phạm vi kiểm thử

Đối tượng định lượng của thực nghiệm Mocking là tầng **Service** — nơi tập trung toàn bộ logic nghiệp vụ. Trong 18 service impl, **12 lớp nghiệp vụ trọng tâm** được lựa chọn kiểm thử bằng Mockito; 6 lớp còn lại (AuditLog, OTP và 4 adapter hạ tầng) nằm ngoài phạm vi hiện hành.

Ngoài ra, để kiểm chứng các hợp đồng bao quanh tầng Service, đồ án bổ sung một gói kiểm thử đa tầng (controller, repository, entity, config, exception, DTO, JWT filter). Gói này được trình bày riêng và không trộn vào phép so sánh có/không Mock.

**Bảng 3.1. Phạm vi kiểm thử hiện hành (27/10/2026)**

| Khối | Kỹ thuật chính | Số lớp test | Số test |
|---|---|---:|---:|
| Unit Mockito tầng Service | `MockitoExtension` + BDDMockito | 12 | 180 |
| Unit Mockito JWT filter | `MockitoExtension` | 1 | 8 |
| Unit security còn lại | Mockito / direct JUnit | 2 | 15 |
| Standalone MVC | `MockMvcBuilders.standaloneSetup` | 9 | 84 |
| MVC slice | `@WebMvcTest` + `@Import(SecurityConfig)` | 1 | 16 |
| JPA slice | `@DataJpaTest` + H2 | 16 | 81 |
| Direct JUnit | JUnit / AssertJ / Validator / ObjectMapper | 9 | 134 |
| Smoke + demo đối chứng | `@SpringBootTest`, Mockito demo | 3 | 6 |
| **Tổng** | | **53** | **524** |

### 3.1.3. Thiết kế thuận lợi cho Mocking

Mã nguồn Speed Delivery tuân thủ ba nguyên tắc giúp Mocking áp dụng trực tiếp mà không cần sửa đổi kiến trúc:

- Mỗi service có **interface riêng** (interface-based design).
- Phụ thuộc được inject qua **constructor** (`@RequiredArgsConstructor` của Lombok) — Mockito có thể tiêm double qua `@InjectMocks`.
- Controller chỉ nhận request và gọi Service; logic tập trung tại Service.

Hình 3.1 minh họa cách khai báo `AuthServiceImpl` với 11 dependency inject qua constructor:

> **[Hình 3.1. Khai báo AuthServiceImpl với constructor injection]**
> *(Chụp ảnh đoạn code từ file `AuthServiceImpl.java`, dòng 43–60, nền trắng)*

### 3.1.4. Đồ thị phụ thuộc (DOC)

Mỗi lớp SUT phụ thuộc một số DOC khác nhau. Bảng dưới tóm tắt mức độ phức tạp:

**Bảng 3.2. Đồ thị phụ thuộc của các lớp kiểm thử**

| Lớp (SUT) | Số DOC | DOC tiêu biểu | Cấp độ |
|---|---:|---|---|
| `AuthServiceImpl` | 11 | 5 Repository, `PasswordEncoder`, `AuthenticationManager`, `JwtTokenProvider`, `OTPService`, `EmailService`, `AuditLogService` | Nâng cao |
| `OrderServiceImpl` | 11 | 4 Repository, `PaymentService`, `PricingService`, `DistanceService`, `VoucherService`, `NotificationService`, `WalletService` | Nâng cao |
| `DriverServiceImpl` | 5 | 2 Repository, `OrderService`, `NotificationService`, `AuditLogService` | Trung bình |
| `CustomerServiceImpl` | 4 | 3 Repository, `AuditLogService` | Trung bình |
| `WalletServiceImpl` | 3 | `WalletRepository`, `TransactionRepository`, `UserRepository` | Cơ bản |
| `PricingServiceImpl` | **0** | — (pure logic) | Không mock |
| `DistanceServiceImpl` | **0** | — (pure logic) | Không mock |

Ba lớp `PricingServiceImpl`, `DistanceServiceImpl`, `JwtTokenProvider` **cố ý không mock** — minh họa nguyên tắc "không mock logic thuần" (Mục 2.5.2).

---

## 3.2. Môi trường thực nghiệm

**Bảng 3.3. Cấu hình môi trường thực nghiệm**

| Thành phần | Phiên bản / cấu hình |
|---|---|
| Hệ điều hành | Windows 11 |
| JDK | Java 21 (Oracle JDK 21.0.10) |
| Build tool | Apache Maven, Surefire 3.5.2 |
| Framework ứng dụng | Spring Boot 3.4.1 |
| Test framework | JUnit 5 + Mockito 5 (BDDMockito) + AssertJ |
| Test web/security | Spring MockMvc + `spring-security-test` |
| Test JPA slice | `@DataJpaTest` + H2 2.3.232 |
| Đo độ bao phủ | JaCoCo 0.8.12 |
| CSDL runtime | MySQL (ứng dụng); unit Mockito **không kết nối** |
| CSDL test | H2 in-memory cho JPA slice và demo |

Quality gate JaCoCo trong `pom.xml` thiết lập ngưỡng **LINE ≥ 90 %** cho 12 service impl trọng tâm, controller, filter, config, handler, entity, exception và hai package DTO. Gate hiện chỉ áp line coverage; branch coverage đo nhưng chưa chặn build.

---

## 3.3. Thiết kế các kịch bản Unit Test

### 3.3.1. Phân loại theo ba đường dẫn

Mỗi chức năng được phân tích theo ba đường dẫn kiểm thử:

| Đường dẫn | Ký hiệu | Định nghĩa |
|---|:--:|---|
| **Happy path** | HP | Luồng thành công với dữ liệu hợp lệ |
| **Edge case** | ED | Giá trị biên: 0, âm, null, trùng lặp, hết hạn |
| **Exception path** | EX | Ngoại lệ kỳ vọng: DOC lỗi hoặc vi phạm nghiệp vụ |

### 3.3.2. Quy trình áp dụng Mocking

Quy trình 7 bước được áp dụng cho mỗi lớp test:

1. **Phân tích dependency** — liệt kê DOC, phân loại Repository / Service / hạ tầng / logic thuần.
2. **Chọn công cụ** — `@ExtendWith(MockitoExtension.class)`, không nạp Spring context.
3. **Khởi tạo mock & tiêm** — `@Mock` cho từng DOC, `@InjectMocks` cho SUT.
4. **Thiết kế 3 đường dẫn** — HP / ED / EX.
5. **Kiểm chứng kết quả và tương tác** — `then().should(...)`, `shouldHaveNoInteractions()`, `ArgumentCaptor`.
6. **Chạy & đo** — Surefire (thời gian) + JaCoCo (coverage).
7. **Đối chứng có/không Mock** — hai lớp demo kiểm thử cùng logic login.

### 3.3.3. Mẫu tổ chức một test case

Mỗi test tuân theo mẫu **Arrange → Act → Assert → Verify** bằng BDDMockito. Hình 3.2 minh họa test case "Email trùng lặp → DuplicateResourceException":

> **[Hình 3.2. Test case TC02 — Email trùng lặp, fail-fast]**
> *(Chụp ảnh đoạn code từ file `AuthServiceImplTest.java`, dòng 138–155, nền trắng)*

Trong test case này, khi `existsByEmail` trả về `true`, service dừng ngay mà không gọi tiếp các DOC phía sau. Phần `Verify` xác nhận điều đó bằng `shouldHaveNoInteractions()` — chứng minh hành vi fail-fast.

### 3.3.4. Ma trận test case tầng Service

Số lượt chạy mỗi lớp lấy từ `run_524_toan_bo.log`:

**Bảng 3.4. Ma trận test case tầng Service**

| Lớp test | Lượt | DOC mock | Kịch bản trọng tâm |
|---|:--:|---:|---|
| `AuthServiceImplTest` | 26 | 11 | Đăng ký / đăng nhập, email & SĐT trùng, tài khoản khóa, refresh token, đổi mật khẩu |
| `OrderServiceImplTest` | 20 | 11 | Tạo đơn, áp voucher, gán tài xế, chuyển trạng thái, hủy đơn |
| `VoucherServiceImplTest` | 18 | 1 | Voucher hết hạn / hết lượt / chưa hiệu lực, cap maxDiscount |
| `PricingServiceImplTest` | 22 | **0** | Base price, phí km, phụ phí cân nặng (parameterized) |
| `DriverServiceImplTest` | 20 | 5 | Toggle availability, nhận / từ chối / hoàn thành đơn |
| `WalletServiceImplTest` | 16 | 3 | Nạp thu nhập, rút tiền, lịch sử giao dịch |
| `CustomerServiceImplTest` | 12 | 4 | Profile, CRUD địa chỉ, sai chủ sở hữu |
| `PaymentServiceImplTest` | 10 | 2 | CASH / BANK_TRANSFER, hoàn tiền, amount null / âm |
| `DistanceServiceImplTest` | 10 | **0** | Haversine, ước lượng thời gian (parameterized) |
| `AdminServiceImplTest` | 10 | 5 | Dashboard, bật / tắt / xóa user |
| `NotificationServiceImplTest` | 9 | 1 | Gửi thông báo, đánh dấu đã đọc |
| `ReviewServiceImplTest` | 7 | 5 | Tạo đánh giá, rating ngoài khoảng, đơn chưa giao |
| **Tổng** | **180** | | |

### 3.3.5. Ma trận kỹ thuật Mockito × đường dẫn

**Bảng 3.5. Ánh xạ kỹ thuật Mockito theo đường dẫn**

| Kỹ thuật Mockito | HP | ED | EX |
|---|:--:|:--:|:--:|
| `given(...).willReturn(value)` | ✅ | ✅ | — |
| `given(...).willThrow(ex)` | — | — | ✅ |
| `willReturn(false / Optional.empty())` | — | ✅ | ✅ |
| `then(m).should(...)` (times / never) | ✅ | ✅ | ✅ |
| `then(m).shouldHaveNoInteractions()` | — | — | ✅ |
| `ArgumentCaptor` | ✅ | ✅ | — |
| `InOrder` | ✅ | — | — |

---

## 3.4. Xây dựng và thực thi Unit Test

### 3.4.1. Cấu trúc lớp test Mockito

Mỗi lớp test tầng Service được tổ chức theo cấu trúc thống nhất:

- **Khai báo mock**: `@Mock` cho từng DOC.
- **Tiêm SUT**: `@InjectMocks` cho service impl.
- **Dữ liệu dùng chung**: `@BeforeEach` khởi tạo entity, request.
- **Nhóm test**: `@Nested` theo nhóm chức năng.

Hình 3.3 minh họa cấu trúc khai báo của `OrderServiceImplTest` — lớp có 11 DOC:

> **[Hình 3.3. Khai báo mock và @InjectMocks trong OrderServiceImplTest]**
> *(Chụp ảnh đoạn code từ file `OrderServiceImplTest.java`, dòng 37–53, nền trắng)*

### 3.4.2. Minh họa các kỹ thuật Mockito

#### a) Stub giá trị trả về và kiểm chứng tương tác (Happy Path)

Hình 3.4 minh họa test case đăng ký thành công (`TC01`). Tất cả DOC được stub trả về giá trị hợp lệ, sau đó `then().should()` xác minh mỗi DOC được gọi đúng một lần:

> **[Hình 3.4. TC01 — Đăng ký thành công, happy path]**
> *(Chụp ảnh đoạn code từ file `AuthServiceImplTest.java`, dòng 107–136, nền trắng)*

#### b) Giả lập ngoại lệ và kiểm chứng fail-fast (Exception Path)

Khi cần kiểm thử tình huống lỗi, chỉ cần một dòng `willThrow()`. Hình 3.5 cho thấy: nếu `authenticationManager.authenticate()` ném `DataAccessResourceFailureException` ("DB sập"), các DOC phía sau hoàn toàn không được gọi — chứng minh cơ chế fail-fast:

> **[Hình 3.5. DEMO-2 — Mô phỏng DB sập, fail-fast]**
> *(Chụp ảnh đoạn code từ file `MockingDemoTest.java`, dòng 126–142, nền trắng)*

#### c) ArgumentCaptor — bắt đối số truyền vào mock

ArgumentCaptor cho phép "bắt" đối tượng mà SUT truyền vào DOC, rồi kiểm tra chi tiết từng trường. Hình 3.6 minh họa: sau khi `authService.register()` chạy xong, ta capture đối tượng `User` được truyền vào `userRepository.save()` và xác minh email, fullName, password đã mã hóa:

> **[Hình 3.6. TC05 — ArgumentCaptor kiểm tra User được save]**
> *(Chụp ảnh đoạn code từ file `AuthServiceImplTest.java`, dòng 192–218, nền trắng)*

#### d) Test không mock — logic thuần (Parameterized)

`PricingServiceImpl` không có DOC nào, nên test trực tiếp bằng `@ParameterizedTest` + `@CsvSource`. Hình 3.7 minh họa cách kiểm thử phụ phí cân nặng với nhiều bộ dữ liệu biên:

> **[Hình 3.7. PricingServiceImplTest — @ParameterizedTest không mock]**
> *(Chụp ảnh đoạn code từ file `PricingServiceImplTest.java`, dòng 58–94, nền trắng)*

#### e) Validate voucher — Edge case

Hình 3.8 minh họa các edge case của `VoucherServiceImplTest`: voucher không tồn tại, bị vô hiệu hóa, hết hạn:

> **[Hình 3.8. VoucherServiceImplTest — Validate voucher edge case]**
> *(Chụp ảnh đoạn code từ file `VoucherServiceImplTest.java`, dòng 57–79, nền trắng)*

### 3.4.3. Kết quả chạy toàn bộ bộ test

Từ `run_524_toan_bo.log`:

```
[INFO] Tests run: 524, Failures: 0, Errors: 0, Skipped: 0
[INFO] Analyzed bundle 'Speed Delivery' with 66 classes
[INFO] BUILD SUCCESS
[INFO] Total time:  01:06 min
```

→ **524/524 PASS**, 0 failure, 0 error. Lệnh `mvn clean verify` chạy Surefire, JaCoCo report và `jacoco:check` — tổng thời gian pipeline **01:06 min**.

### 3.4.4. Thời gian thực thi theo lớp

**Bảng 3.6. Thời gian Surefire của 12 lớp tầng Service**

| Lớp test | Test | Time (s) |
|---|--:|--:|
| `AuthServiceImplTest` | 26 | 0,117 |
| `OrderServiceImplTest` | 20 | 0,449 |
| `WalletServiceImplTest` | 16 | 0,308 |
| `VoucherServiceImplTest` | 18 | 0,048 |
| `CustomerServiceImplTest` | 12 | 0,174 |
| `DriverServiceImplTest` | 20 | 0,071 |
| `AdminServiceImplTest` | 10 | 0,178 |
| `NotificationServiceImplTest` | 9 | 0,023 |
| `ReviewServiceImplTest` | 7 | 0,145 |
| `PricingServiceImplTest` | 22 | 0,052 |
| `DistanceServiceImplTest` | 10 | 0,149 |
| `PaymentServiceImplTest` | 10 | 0,163 |
| **Tổng 12 lớp** | **180** | **1,877** |

180 test tầng Service hoàn thành trong chưa đầy 2 giây — trung bình **10,4 ms/test**. Con số này thỏa mãn yêu cầu FIRST (Fast) và đủ nhanh để chạy ở mọi lần commit.

### 3.4.5. Bằng chứng tính độc lập

**Bảng 3.7. Kiểm chứng tính cô lập**

| Phép đo | Lệnh | Kết quả | Nguồn |
|---|---|---|---|
| Chạy 1 lớp | `-Dtest=AuthServiceImplTest` | 26/26 PASS | `run_le_auth_524.log` |
| Chạy 1 method | `-Dtest=...#register_Success` | 1/1 PASS | `run_le_1method_524.log` |
| Thứ tự ngẫu nhiên | `surefire.runOrder=random`, 519 test | 519/519 PASS | `run_thu_tu_ngau_nhien_519.log` |
| Toàn bộ mặc định | `mvn clean verify` | 524/524 PASS | `run_524_toan_bo.log` |

Khối unit + slice (519 test) chạy đúng khi chạy lẻ, khi đảo thứ tự, và không cần MySQL hay mạng. 5 test demo bị loại khỏi phép đo random vì cố ý nạp Spring Context + H2 và ghi dữ liệu thật.

### 3.4.6. Thí nghiệm đối chứng: CÓ Mock vs KHÔNG Mock

Hai lớp test cùng kiểm thử logic `AuthServiceImpl.login`:

- `MockingDemoTest` — Mockito thuần, không DB/context.
- `SpringContextDemoTest` — `@SpringBootTest`, H2 in-memory thật.

Hình 3.9 minh họa `MockingDemoTest` chạy 10.000 lần login chỉ với mock:

> **[Hình 3.9. DEMO-1 — 10.000 login với Mock]**
> *(Chụp ảnh đoạn code từ file `MockingDemoTest.java`, dòng 100–124, nền trắng)*

**Bảng 3.8. Kết quả đối chứng CÓ / KHÔNG Mock**

| Phép đo | CÓ Mock | KHÔNG Mock (Spring + H2) |
|---|---|---|
| 1 lần login | 10.000 login = **1,711 ms** → **171 µs/login** | 10 login thật = **1.088 ms** → **109 ms/login** |
| Chi phí khởi động | **≈ 0 ms** | **13.173 ms** (Spring Context) |
| Thời gian cả lớp | 3 test = **2,6 s** | 2 test = **13,2 s** |

**Tỷ lệ:** `109 ms ÷ 0,171 ms ≈ 636 lần` — Mock nhanh hơn khoảng **636×** cho mỗi thao tác login. Tỷ lệ dao động 223×–636× giữa các lần đo do tải máy; kết luận "Mock nhanh hơn rõ rệt" là nhất quán. Chi phí khởi động Spring Context (**13,2 s**) đã lớn hơn toàn bộ 180 test tầng Service (**1,877 s**).

Mock còn loại bỏ side-effect: email/SMS/OTP không bao giờ được gửi thật, cổng thanh toán chỉ in `[MOCK PAYMENT]` trong log.

### 3.4.7. Bộ test mở rộng ngoài tầng Service

**Bảng 3.9. Tổng hợp bộ test theo khối (27/10/2026)**

| Khối | Lớp test | Test | Thời gian Surefire |
|---|---:|---:|---:|
| Unit Mockito tầng Service | 12 | 180 | 1,877 s |
| Unit Mockito JWT filter | 1 | 8 | 0,184 s |
| Unit security còn lại | 2 | 15 | 0,127 s |
| Standalone MVC | 9 | 84 | 3,569 s |
| MVC slice (security) | 1 | 16 | 6,269 s |
| JPA slice (H2) | 16 | 81 | 3,873 s |
| Direct JUnit | 9 | 134 | 4,861 s |
| Smoke + demo | 3 | 6 | 15,843 s |
| **Tổng** | **53** | **524** | **38,679 s** |

Mỗi tầng dùng kỹ thuật phù hợp để tránh over-mocking:

- Controller test dùng **standalone MockMvc**: chạy controller thật, handler thật, validation thật — chỉ mock service.
- Repository test dùng **`@DataJpaTest` + H2**, kiểm tra truy vấn, unique constraint, phân trang — không mock repository.
- Entity/DTO/exception test dùng **JUnit trực tiếp**, không Spring context.

### 3.4.8. Tiến hóa số đo qua các mốc

**Bảng 3.10. Tiến hóa coverage qua 3 mốc**

| Mốc | Số test | Toàn dự án (line) | Service 12 lớp (line) |
|---|---:|---:|---:|
| 30/09 – 01/10/2026 | 163 | 68,6 % | 79,0 % |
| 18/10/2026 | 194 | 75,2 % | 97,8 % |
| 27/10/2026 | **524** | **93,44 %** | **97,85 %** |

Coverage toàn dự án tăng từ 75,2 % lên 93,44 % chủ yếu nhờ 323 test ngoài Service, không phải nhờ cải thiện chất lượng Mocking. Coverage 12 lớp trọng tâm ổn định ở mức ~97,8 %.

---

## 3.5. Đánh giá kết quả thực nghiệm

### 3.5.1. Thời gian chạy

| Chỉ số | Kết quả |
|---|---|
| 180 test Mockito tầng Service | **1,877 s** (≈ 10,4 ms/test) |
| 188 test Mockito service + JWT filter | **2,061 s** |
| `mvn clean verify` cả bộ 524 lượt | **01:06 min** |
| 1 login có Mock | **0,171 ms** |
| 1 login không Mock | **108,80 ms** (≈ 636×) |

188 test Mockito thuần chạy trong ~2,1 giây — phù hợp để chạy ở mọi lần commit. Toàn bộ 524 test kết thúc trong 1 phút 6 giây, vẫn chấp nhận được cho quality gate trước khi merge.

### 3.5.2. Độ bao phủ mã nguồn

Số liệu từ `jacoco_do_bao_phu_524.csv`:

**Bảng 3.11. Tổng hợp coverage (27/10/2026)**

| Phạm vi | Line | Branch |
|---|---|---|
| **Toàn dự án** (66 lớp) | 1.240/1.327 = **93,44 %** | 164/224 = **73,21 %** |
| **12 lớp trọng tâm** | 819/837 = **97,85 %** | 146/202 = **72,28 %** |
| Controller (9 lớp) | 116/116 = **100 %** | — |
| Entity (16 lớp) | 56/56 = **100 %** | — |
| Exception (7 lớp) | 52/52 = **100 %** | — |
| Config (2 lớp) | 41/41 = **100 %** | — |

**Bảng 3.12. Coverage theo lớp service trọng tâm**

| Lớp | % Line | % Branch |
|---|:--:|:--:|
| `PaymentServiceImpl` | **100 %** | 100 % |
| `PricingServiceImpl` | **100 %** | 100 % |
| `WalletServiceImpl` | **100 %** | 100 % |
| `DriverServiceImpl` | **100 %** | 90,0 % |
| `AdminServiceImpl` | **100 %** | 83,3 % |
| `NotificationServiceImpl` | **100 %** | — |
| `DistanceServiceImpl` | **100 %** | — |
| `VoucherServiceImpl` | **100 %** | 95,0 % |
| `AuthServiceImpl` | **100 %** | 78,1 % |
| `CustomerServiceImpl` | 96,1 % | 70,0 % |
| `OrderServiceImpl` | 94,9 % | 47,0 % |
| `ReviewServiceImpl` | 93,3 % | 85,7 % |
| **Tổng 12 lớp** | **97,85 %** | **72,28 %** |

12/12 lớp trọng tâm đạt ≥ 93,3 % line, trong đó **9 lớp đạt 100 %**. Quality gate `jacoco:check` xác minh tự động trong `mvn verify` — build sẽ thất bại nếu bất kỳ lớp nào tụt dưới 90 %.

Branch coverage của `OrderServiceImpl` (47,0 %) và `AuthServiceImpl` (78,1 %) còn thấp — do hai lớp này có nhiều nhánh rẽ phức tạp, chưa được phủ hết. Đây là hướng cải thiện ở Chương 4.

### 3.5.3. Tính độc lập

**Bảng 3.13. Đánh giá tính cô lập**

| Chỉ báo | Cách kiểm chứng | Kết quả |
|---|---|---|
| Không phụ thuộc MySQL/network | Chạy khi MySQL không bật | 524/524 PASS |
| Không chia sẻ trạng thái | `@BeforeEach` tạo mock mới; JPA slice rollback | PASS |
| Thứ tự không ảnh hưởng | Random 519 test | 519/519 PASS |
| Không gọi dịch vụ ngoài | Email/SMS/Payment là mock | Chỉ thấy `[MOCK PAYMENT]` |

Khối unit + slice 519 test đạt tính cô lập theo F.I.R.S.T [1]. Riêng 5 test demo cố ý dùng Spring Context + H2 và ghi dữ liệu thật; nếu trộn random toàn bộ 524, dữ liệu demo có thể ảnh hưởng `LogRepositoryTest` (xem Mục 4.2).

### 3.5.4. Tổng hợp đối chiếu tiêu chí

**Bảng 3.14. Tổng hợp kết quả đối chiếu**

| Tiêu chí | Ngưỡng | Kết quả thực đo | Đánh giá |
|---|---|---|---|
| Kết quả test | 0 failure | **524/524 PASS** | ✅ |
| Execution time | Nhanh, chạy mỗi commit | 188 test Mockito ≈ 2,1 s | ✅ |
| Coverage tầng Service | ≥ 90 % | 12 lớp **97,85 %** line (9 lớp 100 %) | ✅ |
| Quality gate | PASS khi `mvn verify` | PASS | ✅ |
| Coverage toàn dự án | ≥ 60 % | **93,44 %** line / **73,21 %** branch | ✅ |
| Branch coverage lớp trọng yếu | ≥ 85 % | Order 47,0 %, Auth 78,1 % | ❌ cần bổ sung |
| Test Isolation | Random 100 %, 0 flaky | 519/519 random, 0 flaky | ✅ |
| Đối chứng có/không Mock | Mock nhanh hơn | ≈ 636× | ✅ |
