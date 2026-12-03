# CHƯƠNG 3 (ĐỒNG BỘ) — THỰC NGHIỆM ĐỐI CHỨNG 50 TEST DÙNG MOCK vs 50 TEST KHÔNG DÙNG MOCK

> **Phạm vi.** Tài liệu này chốt lại thực nghiệm đối chứng **1–1 theo 50 mã kịch bản**: 50 test
> dùng Mockito (Phương án A) và 50 test không dùng Mock (Phương án B, Repository thật + H2), mỗi
> cặp cùng nghiệp vụ – cùng đầu vào – cùng kỳ vọng. Số liệu lấy từ 5 lượt chạy xen kẽ thứ tự và
> 3 báo cáo JaCoCo, không dùng bất kỳ số ước lượng nào.
>
> **Nguồn số liệu chuẩn.** `experiment-results/exp50/` (summary.json, metrics_summary.csv,
> per_run.csv, coverage_summary.csv, test_inventory.csv) sinh bởi
> `experiment-results/scripts/collect_chapter3_metrics.py`.
> **Dữ liệu thô.** `experiment-results/raw/exp50/` (log Maven, XML Surefire, JaCoCo CSV) và
> `experiment-results/raw/ab2/ab2-runs-raw.csv` (micro-benchmark).
>
> **Phiên bản mã nguồn.** Git `08bc115`, nhánh `version2`. Mã production không thay đổi.
> **Môi trường.** Windows 11, Oracle JDK 21.0.10, Maven 3.9.16, Spring Boot 3.4.1, JaCoCo 0.8.12,
> Surefire 3.5.2, H2 2.3.232.

---

## 1. Thiết kế thực nghiệm

### 1.1. Danh mục 10 module × 50 cặp kịch bản

| Module | Tiền tố mã | Số cặp | Lớp Service bị kiểm chứng |
|---|---|---:|---|
| Auth | AU-01..06 | 6 | `AuthServiceImpl` |
| Order | OR-01..06 | 6 | `OrderServiceImpl` |
| Voucher | VO-01..05 | 5 | `VoucherServiceImpl` |
| Pricing | PR-01..04 | 4 | `PricingServiceImpl` |
| Driver | DR-01..05 | 5 | `DriverServiceImpl` |
| Wallet | WA-01..04 | 4 | `WalletServiceImpl` |
| Customer | CU-01..04 | 4 | `CustomerServiceImpl` |
| Payment | PM-01..04 | 4 | `PaymentServiceImpl` |
| Distance | DI-01..03 | 3 | `DistanceServiceImpl` |
| Admin | AD-01..03 | 3 | `AdminServiceImpl` |
| Notification | NO-01..03 | 3 | `NotificationServiceImpl` |
| Review | RE-01..03 | 3 | `ReviewServiceImpl` |
| **Tổng** | | **50** | **12 lớp Service** |

Mỗi mã được triển khai **một test method** ở mỗi phương án; 49 mã là test thường và mã
`PR-03` dùng `@ParameterizedTest` với 4 bộ dữ liệu ở **cả hai nhóm**, nên mỗi lượt chạy cho
**53 lượt thực thi** trên **50 test case thiết kế** – vẫn đảm bảo quan hệ 1–1 giữa hai nhóm.

### 1.2. Phương án A – Mock (tái dùng test có sẵn)

- 50 test Mockito hiện hữu trong `com.speed.delivery.service.impl.*ServiceImplTest`, dùng
  `@ExtendWith(MockitoExtension.class)` + BDDMockito.
- Được gắn `@Tag("exp-mock")` đúng 50 phương thức; **không xóa, không sửa logic** test cũ.

### 1.3. Phương án B – No-Mock (viết mới)

- Package `com.speed.delivery.experiment.nomock`, lớp cơ sở `AbstractNoMockExperiment`
  (`@SpringBootTest(webEnvironment = MOCK)` + `@ActiveProfiles("test")` + `@Transactional`).
- Dùng **Repository thật + H2 in-memory**, không mock bất kỳ Depended-On Component nội bộ nào.
- 50 test case No-Mock (53 lượt thực thi) gắn `@Tag("exp-nomock")`, ánh xạ 1–1 với 50 mã của
  Phương án A.
- **Lưu ý phạm vi:** nhóm B "không mock Repository nội bộ"; các dịch vụ hạ tầng ngoài
  (`EmailServiceImpl`, `SMSServiceImpl`, `MapServiceImpl`, `FileStorageServiceImpl`) vốn đã là
  no-op trong mã chính nên H2 không phát sinh gọi mạng/SMTP thật.

### 1.4. Lệnh chạy

```bash
mvn -B -f speed-backend/pom.xml clean test "-Dgroups=exp-mock"
mvn -B -f speed-backend/pom.xml clean test "-Dgroups=exp-nomock"
mvn -B -f speed-backend/pom.xml clean test "-Dgroups=exp-mock | exp-nomock"
```

### 1.5. Quy trình đo

- Đúng **5 lượt chạy mỗi nhóm**, đổi thứ tự xen kẽ **M→N, N→M, M→N, N→M, M→N** để triệt tiêu
  ảnh hưởng của thứ tự (máy nóng/lạnh).
- Mỗi lượt dùng `clean test` → điều kiện biên dịch giống nhau cho cả hai nhóm.
- Thời gian ghi nhận ở 3 mức: **wall-clock** (đồng hồ ngoài), **Maven `Total time`**, và
  **Surefire** (thời gian chạy test, không tính khởi động JVM/Maven).
- Mỗi lượt xuất một báo cáo JaCoCo (`jacoco-{mock,nomock}-run-0X.csv`); thêm một lượt gộp
  `combined` cho báo cáo hợp nhất.

---

## 2. Kết quả thực thi (5 lượt × 2 nhóm)

### 2.1. Xác nhận số lượng và độ ổn định

Cả **10 lượt** đều cho **Tests run: 53, Failures: 0, Errors: 0, Skipped: 0** (50 test case thiết
kế; mã `PR-03` nhân 4 bộ dữ liệu). Không có lượt nào lỗi, không có test bị bỏ qua. Lượt gộp
`combined` chạy **106 lượt thực thi** (100 test case thiết kế), cũng 0 lỗi.

### 2.2. Thời gian theo nhóm

| Chỉ số | 50 test dùng Mock | 50 test không dùng Mock |
|---|---:|---:|
| Số test (thiết kế / lượt thực thi) | 50 / 53 | 50 / 53 |
| Maven `Total time` (tb) | **32,526 s** | **45,717 s** |
| Surefire (tb) | **8,315 s** | **20,961 s** |
| Wall-clock (tb) | 35,435 s | 48,471 s |
| Khởi động Spring (tb) | N/A | **15,322 s** |
| ms mỗi test (theo Surefire) | 166,30 ms | 419,22 ms |
| Surefire min – max | 7,055 – 10,631 s | 20,197 – 21,439 s |
| Độ lệch chuẩn Surefire | 1,412 s | 0,525 s |

**Tỷ số No-Mock / Mock:** Maven **1,41 lần** (No-Mock chậm hơn **28,85 %**); Surefire **2,52 lần**.

### 2.3. Thời gian từng lượt

| Lượt | Thứ tự | Mock – Maven (s) | Mock – Surefire (s) | No-Mock – Maven (s) | No-Mock – Surefire (s) |
|---:|---|---:|---:|---:|---:|
| 1 | M→N | 33,877 | 8,004 | 44,201 | 20,197 |
| 2 | N→M | 30,568 | 7,055 | 46,555 | 21,153 |
| 3 | M→N | 34,688 | 10,631 | 45,576 | 21,360 |
| 4 | N→M | 30,795 | 7,375 | 47,637 | 21,439 |
| 5 | M→N | 32,702 | 8,510 | 44,616 | 20,656 |

> **Lưu ý.** Mock dao động 30,6–34,7 s (Maven) và 7,1–10,6 s (Surefire), lượt 3 cao hơn do
> biến động JIT/CPU chứ không do logic test; No-Mock ổn định hơn ở phần Surefire (20,2–21,4 s) vì
> phần lớn thời gian là khởi động context cố định. Bảng tổng hợp dùng trung bình 5 lượt để tránh
> phụ thuộc một lượt.

### 2.4. Diễn giải

Chênh lệch tổng thời gian **đến chủ yếu từ chi phí hạ tầng**, không phải từ thân test:

- Nhóm No-Mock phải **khởi động Spring context (~15,3 s/lượt)** và dựng H2, cộng thêm chi phí
  transaction/proxy. Đây là cái giá cố định trả một lần cho mỗi JVM chạy test.
- Khi **bỏ riêng phần khởi động framework**, xét từng test method: trung vị thời gian một test
  là **16 ms (Mock)** so với **25 ms (No-Mock)** → chênh lệch thân test nhỏ hơn nhiều so với
  chênh lệch tổng.

Kết luận trung thực: về **thời gian tổng**, nhóm Mock nhanh hơn rõ rệt; nhưng phần lớn lợi thế
đến từ việc Mock **không cần dựng Spring/DB**, đúng như bản chất kỹ thuật.

---

## 3. Độ bao phủ mã (JaCoCo)

| Phạm vi | Nhóm | Line | Branch | Method | Instruction |
|---|---|---:|---:|---:|---:|
| 12 lớp Service impl | Mock | 55,79 % | 37,13 % | 39,74 % | 50,40 % |
| 12 lớp Service impl | No-Mock | 60,81 % | 38,61 % | 42,31 % | 54,84 % |
| 12 lớp Service impl | Gộp | 60,81 % | 39,11 % | 42,31 % | 54,87 % |
| Gói service.impl | Mock | 50,98 % | 36,41 % | 34,07 % | 46,75 % |
| Gói service.impl | No-Mock | 57,97 % | 37,86 % | 42,86 % | 52,78 % |
| Gói service.impl | Gộp | 57,97 % | 38,35 % | 42,86 % | 52,81 % |

**Nhận xét.** Với **cùng 50 kịch bản**, nhóm No-Mock bao phủ **nhiều dòng mã hơn** nhóm Mock
(60,81 % so với 55,79 % trên 12 lớp Service). Nguyên nhân: khi chạy thật, luồng nghiệp vụ đi qua
**các collaborator thật** (ví dụ `OrderServiceImpl` gọi `PricingServiceImpl`, `VoucherServiceImpl`,
`WalletServiceImpl`…), nên nhiều nhánh/dòng phụ được thực thi; còn nhóm Mock cô lập SUT nên chỉ
chạm đúng các dòng mà test trực tiếp kích hoạt.

Đây là điểm đánh đổi quan trọng: **Mock cho tốc độ và tính cô lập, nhưng độ bao phủ thực tế thấp
hơn** trên cùng số kịch bản.

---

## 4. Micro-benchmark nghiệp vụ `processPayment()`

Đo riêng một nghiệp vụ trên **cùng đầu vào**, warm-up 200 lời gọi + đo 500 lời gọi (`System.nanoTime`),
10 cặp lượt chính thức:

| Chỉ số | Plan A – Mockito | Plan B – Repository thật + H2 |
|---|---:|---:|
| per-call (tb) | **94,347 µs** | **1.739,105 µs** |
| per-call (trung vị) | 76,914 µs | 1.745,702 µs |
| per-call (min – max) | 69,998 – 219,626 µs | 1.458,845 – 1.900,914 µs |
| wall time (tb) | 7,744 s | 21,185 s |
| Khởi tạo Spring (tb) | N/A | 10.030,6 ms |

- **Tỷ số B/A = 18,43 lần**; **cải thiện A so với B = 94,57 %**
  (tính trực tiếp: 1.739,105 / 94,347 = 18,43 và 1 − 94,347/1.739,105 = 94,57 %).
- Độ lệch chuẩn per-call nhóm B (133,7 µs) lớn hơn nhóm A (45,4 µs) → thời gian chạy thật **kém
  ổn định hơn** do phụ thuộc I/O, transaction và JIT của hạ tầng.

---

## 5. Bảng tổng hợp kết luận

| Tiêu chí | Mock (A) | No-Mock (B) | Kết luận |
|---|---|---|---|
| Tốc độ tổng (Maven) | 32,53 s | 45,72 s | Mock nhanh hơn **1,41×** |
| Tốc độ test (Surefire) | 8,32 s | 20,96 s | Mock nhanh hơn **2,52×** |
| Khởi động hạ tầng | 0 s | ~15,3 s | No-Mock trả giá context + H2 |
| Từng test method (trung vị) | 16 ms | 25 ms | Chênh lệch thân test nhỏ |
| Độ bao phủ dòng (12 lớp) | 55,79 % | 60,81 % | No-Mock bao phủ rộng hơn |
| Chi phí lời gọi (processPayment) | 94,35 µs | 1.739,11 µs | Mock nhanh hơn **18,43×** |
| Tính cô lập lỗi | Cao (mỗi test tách biệt) | Thấp hơn (phụ thuộc hạ tầng) | Mock dễ khoanh vùng lỗi |

**Kết luận.** Mock phù hợp khi cần **vòng phản hồi nhanh** và **cô lập** trong quá trình phát
triển; No-Mock phù hợp khi cần **độ bao phủ luồng tích hợp thực tế**. Hai phương án không thay thế
nhau mà bổ trợ, nên một chiến lược kiểm thử tốt dùng cả hai: mock ở tầng unit cho tốc độ, và một
lớp test tích hợp (Repository/H2) cho độ tin cậy luồng thật.

---

## 6. Kiểm chứng

- 5 lượt chạy mỗi nhóm: **53/53 lượt thực thi (50 test case), 0 failures, 0 errors, 0 skipped**
  (kiểm tra bằng assert trong `collect_chapter3_metrics.py`); lượt gộp 106/106.
- Số liệu A/B khớp bản chốt trước đó: `experiment-results/final/bang_doi_chung_ab.csv`
  (ratio của hai trung bình = 18,433; improvement = 94,575 %).
- Biểu đồ: `experiment-results/figures/exp50_thoi_gian.png`, `exp50_tung_luot.png`,
  `exp50_coverage.png`, `exp50_microbench.png`.
