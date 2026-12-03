# Metadata thực nghiệm Speed Delivery

Tài liệu này ghi lại phiên bản mã nguồn, môi trường, phạm vi và cách tái lập các số liệu được sử dụng trong Chương 3 và Chương 4 của khóa luận.

## 1. Phiên bản và phạm vi

- Repository: `https://github.com/DangAnhVu020504/DATN.git`
- Nhánh: `version2`
- Commit production: `08bc115731d78461adca0eeed2e5d601d7f4c653`
- Trạng thái làm việc: mã production không thay đổi; các tệp test thực nghiệm và thư mục `experiment-results/` đang ở trạng thái chưa commit.
- Phạm vi số liệu: 12 lớp `com.speed.delivery.service.impl` và toàn bộ bộ kiểm thử mặc định của dự án.
- Không sử dụng MySQL thật, mạng hoặc dữ liệu production trong quá trình đo.

## 2. Môi trường

| Thành phần | Giá trị |
|---|---|
| Hệ điều hành | Windows 11 |
| JDK | Java 21.0.10 LTS |
| Maven | Apache Maven 3.9.16 |
| Spring Boot | 3.4.1 |
| JUnit | JUnit 5 |
| Mockito | Mockito Extension + BDDMockito |
| AssertJ | Có |
| JaCoCo | 0.8.12 |
| Surefire | 3.5.2 |
| Maven wrapper | `mvnw.cmd` lỗi trong checkout này; dùng Maven hệ thống |

Lệnh đo dùng `mvn` hệ thống, không dùng `mvnw.cmd`.

## 3. Kiểm kê kiểm thử

- 53 test class mặc định được Surefire thực thi.
- 2 test class thực nghiệm A/B được chạy riêng, không khớp pattern Surefire mặc định.
- 517 test method mặc định; 524 lượt thực thi do một số lớp dùng kiểm thử tham số hóa.
- Phân loại 524 lượt thực thi:

| Nhóm | Số lượt | Ghi chú |
|---|---:|---|
| Unit Test (Mock) | 249 | 148 test Service dùng Mockito, 84 standalone MVC, 17 Security/Config |
| MVC Slice (Spring) | 16 | `SecurityConfigWebTest`, dùng `@MockitoBean` |
| Unit Test (No Mock) | 173 | 32 test Service không Mock (Distance, Pricing) + 141 test trực tiếp |
| Demo (Mockito) | 3 | `MockingDemoTest` |
| Spring Context/Integration | 2 | `SpringContextDemoTest` |
| JPA Slice | 81 | `@DataJpaTest` + H2 |
| **Tổng** | **524** | 0 failures, 0 errors, 0 skipped |

Tổng hợp theo Mock:

- Có sử dụng Mockito: `249 + 16 + 3 = 268` lượt.
- Không sử dụng Mockito: `173 + 81 + 2 = 256` lượt.

Trong 12 lớp Service:

- 180 lượt thực thi.
- 148 lượt dùng Mockito.
- 32 lượt không dùng Mockito (`DistanceServiceImplTest` 10, `PricingServiceImplTest` 22).

## 4. Thực thi bộ kiểm thử

- 1 lượt warm-up + 5 lượt chính thức.
- Mỗi lượt chạy: `mvn -B clean verify`.
- Kết quả cả 5 lượt: 524 test, 0 failures, 0 errors, 0 skipped.
- Thời gian Maven trung bình: 59,350 giây.
- Thời gian Surefire trung bình: 36,587 giây.
- Thời gian Surefire từng lượt: 40,870; 37,281; 34,805; 33,865; 36,115 giây.
- Thời gian Maven từng lượt: 65,000; 63,000; 56,719; 54,876; 57,157 giây.

Thời gian theo nhóm (lượt run-05):

| Nhóm | Số lượt | Thời gian (s) | ms/lượt |
|---|---:|---:|---:|
| Service dùng Mockito | 148 | 3,318 | 22,42 |
| Service không Mock | 32 | 0,257 | 8,03 |
| Controller/Standalone MVC | 84 | 3,185 | 37,92 |
| Security/Config | 17 | 3,839 | 225,82 |
| MVC Slice | 16 | 6,454 | 403,38 |
| JPA Slice | 81 | 3,512 | 43,36 |
| Direct JUnit/AssertJ | 141 | 0,997 | 7,07 |
| Demo Mockito | 3 | 2,433 | 811,00 |
| Spring Context demo | 2 | 12,120 | 6.060,00 |
| **Bộ mặc định** | **524** | **36,115** | **68,92** |

## 5. Thực nghiệm đối chứng A/B

### Thiết kế

- Nghiệp vụ: `PaymentServiceImpl.processPayment`.
- Tham số: `amount = 40000`, `method = PaymentMethod.CASH`.
- Mỗi lượt: 200 lời gọi warm-up + 500 lời gọi đo.
- Phương án A:
  - Pure Mockito, không Spring, không cơ sở dữ liệu.
  - `OrderRepository` và `PaymentRepository` là mock.
  - 700 order id được chuẩn bị cho mỗi lượt.
- Phương án B:
  - `@SpringBootTest`, `@ActiveProfiles("test")`.
  - H2 in-memory, repository thật, transaction thật.
  - 700 order thật được tạo trước khi đo.
- Chạy 1 lượt warm-up + 10 lượt chính thức mỗi phương án, luân phiên A/B.
- Tất cả 20 lượt chính thức đều thành công.

### Kết quả

| Chỉ số | Phương án A | Phương án B |
|---|---:|---:|
| Số lượt chính thức | 10 | 10 |
| Số lời gọi đo mỗi lượt | 500 | 500 |
| Thời gian mỗi lời gọi (trung bình) | 87,067 µs | 1.511,898 µs |
| Trung vị mỗi lời gọi | 83,221 µs | 1.491,040 µs |
| Thời gian Maven mỗi lượt (trung bình) | 8,353 s | 22,038 s |
| Thời gian khởi tạo Spring (trung bình) | N/A | 10.687,7 ms |

- Mức cải thiện tốc độ của A so với B: 94,241%.
- Tỷ lệ tốc độ B/A: 17,365 lần.

### Diễn giải

Phương án B bao gồm khởi tạo Spring context, proxy, transaction và H2; do đó chênh lệch phản ánh cả chi phí hạ tầng, không chỉ chi phí của Mock. Đây là so sánh có kiểm soát trên cùng một nghiệp vụ, không phải so sánh 50 test Service với 81 test JPA.

## 6. Độ bao phủ

Nguồn: `speed-backend/target/site/jacoco/jacoco.csv` của lượt run-05.

| Phạm vi | Line (%) | Branch (%) | Method (%) | Instruction (%) |
|---|---:|---:|---:|---:|
| 12 lớp service | 97,85 | 72,28 | 86,54 | 93,83 |
| Gói `service.impl` | 91,59 | 70,87 | 80,22 | 88,80 |
| Toàn hệ thống production | 93,44 | 73,21 | 88,12 | 91,28 |

Tất cả 12 lớp Service đạt ngưỡng 90% Line. Branch thấp nhất là `OrderServiceImpl` với 46,97%.

## 7. Lệnh tái lập

```powershell
# Bộ kiểm thử mặc định
mvn -B clean verify

# Phương án A
mvn -B -Dtest=PaymentMockExperiment -Djacoco.skip=true -Dab.run=warmup test
mvn -B -Dtest=PaymentMockExperiment -Djacoco.skip=true -Dab.run=A1 test

# Phương án B
mvn -B -Dtest=PaymentRealRepositoryExperiment -Djacoco.skip=true -Dab.run=warmup test
mvn -B -Dtest=PaymentRealRepositoryExperiment -Djacoco.skip=true -Dab.run=B1 test
```

Các lệnh trên chạy từ thư mục `speed-backend/`.

## 8. Hạn chế

- Chỉ đo trên một máy, một cấu hình phần cứng.
- Phương án B dùng H2, không dùng MySQL thật.
- A/B chỉ thử nghiệm một nghiệp vụ `processPayment`.
- 500 lời gọi mỗi lượt và 10 lượt chính thức là mẫu nhỏ, chưa đại diện cho mọi nghiệp vụ.
- Chưa đo tác động của logging, CPU, bộ nhớ hoặc chạy song song.
- Chưa đánh giá chất lượng assertion bằng mutation testing.
- Các tệp test/experiment và kết quả chưa được commit; số liệu gắn với trạng thái làm việc hiện tại.

## 9. Bản đồ tệp

- `experiment-results/test-inventory.csv`: 55 dòng kiểm kê test.
- `experiment-results/surefire-summary.csv`: 53 test class mặc định.
- `experiment-results/jacoco-summary.csv`: coverage 12 lớp + 3 phạm vi.
- `experiment-results/paired-comparison.csv`: 10 cặp A/B.
- `experiment-results/runtime-summary.csv`: mean/median/min/max/stdev.
- `experiment-results/suite-runs-raw.csv`: thời gian 6 lượt full suite.
- `experiment-results/raw/suite/`: log, Surefire XML, JaCoCo CSV/XML của 6 lượt.
- `experiment-results/raw/ab/`: log A/B và `ab-runs-raw.csv`.
- `experiment-results/scripts/`: script tái lập inventory, coverage, runtime và hình.
- `experiment-results/figures/`: hình kiến trúc và biểu đồ coverage dùng trong V1.3.
