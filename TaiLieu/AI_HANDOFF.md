# AI_HANDOFF — Thực nghiệm Mock vs No-Mock (Chương 3 & 4)

> File bàn giao tiến độ giữa các model/agent. Đọc file này trước khi tiếp tục.
> Cập nhật sau mỗi giai đoạn. Không chỉ lưu trạng thái trong hội thoại.

## 0. Trạng thái tổng quan

- Repo: `speed-backend/` (Java 21, Spring Boot 3.4.1, Maven 3.9.16, JDK 21.0.10).
- Nhánh: `version2`; HEAD lúc khảo sát: `08bc115`.
- Toolchain đã kiểm tra: `mvn -v` OK; `mvn -q -DskipTests test-compile` OK (baseline biên dịch sạch).
- `mvnw.cmd` lỗi → dùng Maven hệ thống `mvn`.
- H2 in-memory đã có trong `pom.xml` (scope test). Profile test: `src/test/resources/application-test.yml` (không phải `.properties`).

## 1. Giai đoạn 1 — Khảo sát (ĐÃ XONG)

### Hiện trạng mã nguồn test
- 12 lớp `service.impl` có test Mockito sẵn (Auth, Order, Driver, Voucher, Wallet, Payment,
  Customer, Admin, Notification, Review, Pricing, Distance).
- Các lớp test này dùng `@ExtendWith(MockitoExtension.class)`, BDDMockito, ArgumentCaptor.
- **Chưa có** `@Tag("exp-mock")` / `@Tag("exp-nomock")`.
- **Chưa có** package `com.speed.delivery.experiment.nomock`.
- **Chưa có** test No-Mock ở tầng service với Repository thật + H2. Các test repository hiện có
  là `@DataJpaTest` (kiểm tra repository), không phải kiểm chứng service.

### Dịch vụ hạ tầng bên ngoài (an toàn khi chạy No-Mock)
`EmailServiceImpl`, `SMSServiceImpl`, `MapServiceImpl`, `FileStorageServiceImpl` trong MÃ CHÍNH
đã là no-op (chỉ log / trả dữ liệu giả). `OTPServiceImpl` chỉ ghi DB. Vì vậy `@SpringBootTest` +
H2 **không** phát sinh gọi mạng/SMTP thật. Phải ghi rõ điều này trong báo cáo: Phương án B
"không mock Repository nội bộ", nhưng tầng hạ tầng ngoài vốn đã là no-op trong mã chính.

### Thực nghiệm cũ đã có (KHÔNG xóa)
- `experiment-results/` chứa dữ liệu suite đầy đủ run-06..run-10 + A/B micro-benchmark (`ab2`).
- `demo/PaymentMockExperiment.java`, `demo/PaymentRealRepositoryExperiment.java`: benchmark
  `processPayment()` A vs B (warmup 200, đo 500, `System.nanoTime()`), in dòng `AB_RESULT ...`.
- Nhiều DOCX báo cáo cũ ở thư mục gốc (V1.3, V1.4, ...).

### Catalog 50 cặp (bản khảo sát ban đầu — đã thay bằng catalog 12 lớp ở mục 2)
| Mã prompt | Test Mock hiện có (ví dụ) |
|---|---|
| PM-01..05 | `PaymentServiceImplTest`: PM-TC01, TC02, TC04, TC08, TC07 |
| VO-01..05 | `VoucherServiceImplTest`: validate_Success, validate_Expired, validate_BelowMinOrder, validate_UsageLimitReached, apply_Percentage_MaxDiscount |
| NO-01..03 | `NotificationServiceImplTest`: sendNotification_Success (NF-TC01), markAsRead_NotFound (NF-TC06), deleteNotification_NotFound (NF-TC09) |
| (các mã còn lại) | đọc từng `*ServiceImplTest` để chọn đúng phương thức khi gắn tag |

## 2. Quyết định thiết kế đã chốt

- **Phương án A (Mock)**: tái dùng test hiện có, gắn `@Tag("exp-mock")` đúng 50 test case.
  Không xóa/không sửa logic test cũ; test vẫn chạy trong suite mặc định.
- **Phương án B (No-Mock)**: tạo mới `com.speed.delivery.experiment.nomock`, dùng
  `@SpringBootTest` + `@ActiveProfiles("test")` + `@Transactional` + Repository thật + H2.
  Đúng 50 test case, gắn `@Tag("exp-nomock")`.
- 1–1 tương đương theo 50 mã catalog (cùng nghiệp vụ, cùng input, cùng kỳ vọng).
- Catalog chốt theo Bảng 3.3 gồm **12 lớp**: AU 6, OR 6, VO 5, PR 4, DR 5, WA 4, CU 4, PM 4,
  DI 3, AD 3, NO 3, RE 3. Riêng **PR-03** dùng `@ParameterizedTest` 4 bộ dữ liệu ở cả hai nhóm
  → 50 test case nhưng **53 lượt thực thi/lượt chạy**, 106 lượt cho lượt gộp.
- Thời gian (ms) thống nhất trong báo cáo; dữ liệu thô µs → quy đổi.
- Không tạo số liệu nếu thiếu; ghi `N/A`/giới hạn.

## 3. Tiến độ theo giai đoạn

| Giai đoạn | Trạng thái | Ghi chú |
|---|---|---|
| 1 Khảo sát | DONE | File này |
| 2 Xây bộ test | DONE | Đủ 50 Mock + 50 No-Mock test case trên 12 lớp (tag `exp-mock` / `exp-nomock`) |
| 3 Xác minh | DONE | `-Dgroups=exp-mock` và `-Dgroups=exp-nomock` đều **53 lượt thực thi, 0 fail** |
| 4 Thực nghiệm 5 lượt + JaCoCo | DONE | 5 lượt xen kẽ M→N/N→M/... (53/53, 0 fail) + JaCoCo từng nhóm + micro-bench processPayment |
| 5 Phân tích | DONE | `collect_chapter3_metrics.py` → `experiment-results/exp50/` (50 designed / 53 executions) |
| 6 Viết + đồng bộ Ch3/Ch4 + DOCX | DONE | `BAO_CAO_CHUONG_3/4*.md` + `CHUONG_3/4_DONG_BO*.docx` + `V1.6_DONG_BO_50_50.docx` + 4 hình |
| 7 Kiểm tra cuối + audit | DONE | `verify_exp50.py` → 46/46 PASS |

## 4. File sẽ tạo (theo prompt mục XIV)
- `scripts/collect_chapter3_metrics.py`
- `docs/chapter3_synced_report.md` / `.docx`
- `docs/hinh_coverage_10_services.png`
- `docs/analysis_results.md`, `docs/metrics_summary.csv`, `docs/coverage_summary.csv`,
  `docs/test_inventory.csv`, `docs/audit_log.md`
- `docs/BAO_CAO_KHOA_LUAN_DA_DONG_BO.docx` (bản mới, KHÔNG ghi đè gốc)
- `experiment-results/raw/{mock,nomock}/run-0X/`, `coverage/`, `summary/`, `logs/`

## 5. Lệnh cần dùng
```
mvn -q -DskipTests test-compile
mvn test -Dgroups="exp-mock"
mvn test -Dgroups="exp-nomock"
mvn test -Dgroups="exp-mock | exp-nomock"
mvn clean test jacoco:report -Dgroups="exp-nomock"
```
(Lưu ý: JaCoCo `check` gắn ở `verify`, không chặn `test`.)

## 6. Vấn đề tồn tại / cần quyết
- **ĐÃ GIẢI QUYẾT:** catalog 50 mã ↔ 50 phương thức Mock đã đối chiếu và gắn tag xong, đúng
  Bảng 3.3 của bản `(15).docx` (12 lớp, có Pricing/Distance).
- **ĐÃ GIẢI QUYẾT:** No-Mock chain đã seed đủ dữ liệu qua `EntityFixtures` + H2. Hai lỗi đã sửa:
  Admin dùng lại số điện thoại trong 2 test (thêm `uniquePhone()`), Wallet tạo customer trước khi
  lưu User (thêm `userRepository.save`).
- **ĐÃ GIẢI QUYẾT:** `DistanceServiceImplTest` thiếu `import org.junit.jupiter.api.Tag;`.
- **ĐÃ CHỐT:** mỗi nhóm **50 test case thiết kế**, **53 lượt thực thi** do PR-03 có 4 bộ dữ liệu;
  cả hai nhóm cùng cấu trúc nên so sánh vẫn 1–1. Lượt gộp: 100 test case / 106 lượt.
- **ĐÃ CHỐT:** số A/B micro-benchmark và quy mô bộ mặc định **giữ nguyên** (18,43×/94,57%;
  180/524/268-256).
- **Khác biệt chấp nhận (ghi trong báo cáo):**
  - WA-04 trong Bảng 3.3 ghi “rút số tiền bằng 0” nhưng test dùng `-50000` (bám đúng kịch bản
    Mock đã chốt); cần sửa câu chữ Bảng 3.3 khi rà soát cuối.
  - CU-03 Bảng 3.3 nói nhiều địa chỉ mặc định, test seed một địa chỉ (bám kịch bản Mock).
  - AD-02 Bảng 3.3 nói “revenue null”, nhưng No-Mock dùng truy vấn `COALESCE(SUM(...),0)` nên
    kỳ vọng thực tế là 0 — test No-Mock assert 0.
- **Lưu ý:** thêm `@Tag` không loại test khỏi suite mặc định → `mvn test` (không `-Dgroups`) giờ
  chạy thêm ~50 test No-Mock mới. Số liệu 5 lượt lấy qua `-Dgroups` nên không bị ảnh hưởng.

## 7. Bước tiếp theo
1. (Xong) Đồng bộ số liệu mới vào bản thesis chính `(15).docx` → `...V1.6_DONG_BO_50_50.docx`
   bằng `build_thesis_v16_sync_5050.py`.
2. (Xong) Bảng tổng hợp riêng: `experiment-results/report/Bang_tong_hop_thuc_nghiem_Mock_va_khong_Mock.docx`
   (`build_bang_tong_hop_5050_docx.py`), A4 ngang, 22 hàng × 4 cột, 50+50 test case / 53+53 lượt,
   coverage 12 lớp Service, phiên bản Git 08bc115.
3. (Xong) `BAO_CAO_DONG_BO_BANG_SO_LIEU_CHUONG_3_4.docx` đã cập nhật theo số liệu mới
   (audit doc, chỉ để đối chiếu).
4. Còn lại: rà soát câu chữ Bảng 3.3 cho WA-04/CU-03 (xem mục 6), sau đó commit local
   `experiment-results/exp50/`, `experiment-results/raw/exp50/`, các script và `*_DONG_BO*.md/.docx`
   **chỉ khi được lệnh**.

## 9. Đồng bộ vào thesis chính (DONE)
- Script hiện hành: `experiment-results/scripts/build_thesis_v16_sync_5050.py`.
- Nguồn: `4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep (15).docx` (KHÔNG ghi đè).
- Xuất: `4551190066-Dang_Anh_Vu-Khoa-luan-tot-nghiep-V1.6_DONG_BO_50_50.docx`.
- Đã cập nhật tại chỗ: P446 (tốc độ 166,30 / 419,22 ms; 2,52×), P456 (kết luận 50–50),
  **Bảng 3.7** (12 dòng dữ liệu: 53/53 lượt, 8,315/20,961 s, 15,322 s, 32,526/45,717 s,
  coverage 55,79/60,81), chèn bullet kết luận 50–50 vào Chương 4 sau “Kết quả đạt được”.
- Kiểm: 507 đoạn, 14 bảng, 0 số cũ còn sót (đã quét toàn bộ 11 mẫu số liệu thời gian/bao phủ cũ
  và chuỗi “50/50”).
- **Lưu ý:** script cũ `build_thesis_v15_merge_5050.py` trỏ tới `(9).docx` đã không còn tồn tại;
  chỉ dùng để tham khảo lịch sử. Bản V1.5 cũ cũng đã lỗi thời so với V1.6.

## 8. Tổng kết số liệu chuẩn (đã kiểm chứng 46/46)
- Thực thi: **10 lượt** (5 Mock + 5 No-Mock), mỗi lượt **53 lượt thực thi / 50 test case,
  0 fail/err/skip**; lượt gộp 106 lượt / 100 test case.
- Thời gian (tb 5 lượt): Maven Mock **32,526 s** / No-Mock **45,717 s** (1,41×); Surefire Mock
  **8,315 s** / No-Mock **20,961 s** (2,52×); khởi động Spring No-Mock **15,322 s**; wall-clock
  **35,435 s** / **48,471 s**.
- Coverage 12 lớp Service (mẫu 50 test/nhóm): Mock **55,79 %** / No-Mock **60,81 %** dòng;
  branch 37,13 % / 38,61 %; gộp line 60,81 %, branch 39,11 %.
- Micro-bench `processPayment`: A **94,347 µs** / B **1.739,105 µs** → **18,433×**, cải thiện **94,575 %**.
- Nguồn: `experiment-results/exp50/{summary.json,metrics_summary.csv,per_run.csv,coverage_summary.csv,test_inventory.csv}`.
- Kiểm chứng: `python experiment-results/scripts/verify_exp50.py` → **46/46 PASS**.

## 10. Sơ đồ kiến trúc UML Controller – Service – Repository (DONE)
- Nguồn PlantUML: `experiment-results/figures/uml_kien_truc_controller_service_repository.puml`.
- Render: `plantuml-1.2026.10.jar` (tải về `%TEMP%\opencode\plantuml.jar`); xuất `.png` + `.svg`.
- **Bản chốt (đơn giản, không đè chữ):** 4 khối xếp dọc (Controller → Service → Repository → CSDL),
  mỗi khối 1 dòng nhãn tầng; danh sách lớp chi tiết đặt trong note bên phải từng khối
  (9 Controller, 14 Service + 4 hạ tầng, 16 Repository); mũi tên dọc có nhãn
  (ủy nhiệm / truy xuất / ánh xạ JPA). Kích thước `.png`: **857×755**.
- Số liệu lấy từ mã thật (`@RequestMapping`, constructor injection các `private final`).
- File Word: `SO_DO_KIEN_TRUC_CONTROLLER_SERVICE_REPOSITORY.docx` (A4 ngang, Times New Roman,
  ảnh rộng 16 cm; `build_uml_architecture_docx.py`).
- Lưu ý: khi file `.png` đang mở, PlantUML ghi đè bị lỗi "user-mapped section" → render ra file
  tạm rồi `Copy-Item -Force`.
- Lệnh render lại:
  `java -jar plantuml.jar -charset UTF-8 -tpng -tsvg <file.puml>`
