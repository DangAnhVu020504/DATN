# BÁO CÁO LÀM RÕ CHƯƠNG 3 - SỐ LIỆU THỰC NGHIỆM MOCKING

> **Mục đích.** Tài liệu này giải thích và thống nhất các con số còn mâu thuẫn trong Chương 3
> (đặc biệt là 50 / 180 / 524 / 100), chốt lại bộ số liệu chuẩn của lần chạy mới nhất, và nêu
> chính xác các đoạn văn bản cần thay trong bản thảo.
>
> **Nguồn số liệu chuẩn.** `experiment-results/final/summary.json` và các tệp CSV trong
> `experiment-results/final/`, được tổng hợp từ log/XML/CSV thô trong `experiment-results/raw/`.
>
> **Phiên bản mã nguồn.** Git `08bc115`, nhánh `version2`. Mã production không thay đổi.
> Kiểm tra chéo: `python experiment-results/scripts/verify_cross_check.py` - 79 mục, 0 sai lệch.

---

## 1. Vì sao có bốn con số 50 / 180 / 524 / 100

Bốn con số này đo **bốn thứ khác nhau**; chúng không mâu thuẫn nếu gọi đúng tên.

| Con số | Bản chất | Đơn vị đếm | Nguồn |
|---:|---|---|---|
| **50** | Danh mục **kịch bản thiết kế tiêu biểu** (Bảng 3.3) | kịch bản viết ra để minh họa phương pháp | Bảng 3.3 |
| **180** | **Lượt thực thi** của 12 lớp Service trọng tâm | lần chạy test method (gồm test tham số hóa) | Surefire XML |
| **524** | **Lượt thực thi** của bộ kiểm thử mặc định toàn dự án | lần chạy test method | Surefire XML |
| **100** | Ước lượng cũ, **không có cơ sở** trong Surefire/JaCoCo | - | **Bỏ** |

Chi tiết:

- **50** là kết quả của bước *thiết kế* kịch bản (mục 3.3): 12 lớp Service, phân theo ba đường
  dẫn HP / ED / EX, dùng phân vùng tương đương, giá trị biên, bảng quyết định, chuyển trạng thái.
  Đây là danh mục minh họa, **không phải tổng số test**. Phân bố: 43 kịch bản dùng Mockito, 7
  kịch bản không dùng Mock (Pricing 4, Distance 3).
- **180** là số lượt thực thi thực tế của 12 lớp Service khi chạy Surefire (một số lớp dùng
  `@ParameterizedTest` nên số lượt lớn hơn số test method). 180 = 148 lượt có Mockito + 32 lượt
  không Mockito (`DistanceServiceImplTest` 10, `PricingServiceImplTest` 22).
- **524** là số lượt thực thi của **toàn bộ 53 test class mặc định** (Service + Controller +
  Security + Repository + Entity + DTO + Exception + Config + demo). 524 = 268 lượt có Mockito +
  256 lượt không Mockito.
- **100** từng xuất hiện như một cách nói "khoảng 100 ca kiểm thử" ở bản trước. Nó không khớp
  với bất kỳ thống kê nào từ Surefire. Cách xử lý: **xóa**, thay bằng 180 (Service) và 524 (dự án).

Câu chốt dùng được trong bản thảo:

> "Đề tài thiết kế **50 kịch bản kiểm thử tiêu biểu**; triển khai thành **180 lượt thực thi**
> của 12 lớp Service trọng tâm; toàn bộ 524 lượt của bộ kiểm thử mặc định đều đạt."

---

## 2. Bộ số liệu chuẩn (lần chạy mới nhất)

### 2.1. Thực thi bộ kiểm thử

- Toàn dự án: **524 lượt**, 0 thất bại, 0 lỗi, 0 bỏ qua (cả 5 lượt run-06..run-10).
- 12 lớp Service: **180 lượt** (148 có Mockito / 32 không Mockito).
- Phân bố Mock toàn dự án: **268** lượt có Mockito / **256** lượt không Mockito.
- Thời gian Surefire trung bình 5 lượt: **39,667 s**.
- Phân bố theo nhóm (số lượt / Surefire trung bình):

| Nhóm | Lượt | Có Mock | Không Mock | Surefire tb (s) |
|---|---:|---:|---:|---:|
| Unit Test (Mock) | 249 | 249 | 0 | 9,620 |
| MVC Slice (Spring) | 16 | 16 | 0 | 7,997 |
| Unit Test (No Mock) | 173 | 0 | 173 | 1,059 |
| Demo (Mockito) | 3 | 3 | 0 | 2,621 |
| Spring Context/Integration | 2 | 0 | 2 | 14,877 |
| JPA Slice | 81 | 0 | 81 | 3,493 |
| **Tổng** | **524** | **268** | **256** | **39,667** |

### 2.2. Thực nghiệm đối chứng A/B (cùng nghiệp vụ `processPayment`)

| Chỉ số | A - Mockito | B - Repository thật + H2 |
|---|---:|---:|
| Lượt chính thức | 10 | 10 |
| Warm-up / lượt đo | 200 / 500 | 200 / 500 |
| per call trung bình | **94,347 µs** | **1.739,105 µs** |
| per call trung vị | 76,914 µs | 1.745,702 µs |
| wall time trung bình | 7,744 s | 21,185 s |
| Khởi tạo Spring (tb) | N/A | 10.030,6 ms |
| Tỷ số B/A (tb) | | **18,43 lần** |
| Cải thiện A so với B (tb) | | **94,57 %** |

**Lưu ý diễn giải.** Chênh lệch này phản ánh cả chi phí hạ tầng (Spring context, proxy, H2,
transaction), không chỉ riêng chi phí của Mock. Đây là so sánh có kiểm soát trên **cùng một
nghiệp vụ**, không phải so sánh 50 Service với 81 JPA như bản cũ.

Tỷ số và mức cải thiện được tính **trực tiếp từ hai trung bình hiển thị** để mọi số đều suy ra
được: 18,43 = 1.739,105 / 94,347 (lần) và 94,57 % = 1 - 94,347 / 1.739,105. Cách này khớp với
hai con số 94,35 µs và 1.739,11 µs mà người đọc nhìn thấy trong bảng.

### 2.3. Độ bao phủ (JaCoCo)

| Phạm vi | Line | Branch | Method | Instruction |
|---|---:|---:|---:|---:|
| 12 lớp Service | 97,85 % | 72,28 % | 86,54 % | 93,83 % |
| Gói service.impl | 91,59 % | 70,87 % | 80,22 % | 88,80 % |
| Toàn hệ thống | 93,44 % | 73,21 % | 88,12 % | 91,28 % |

12/12 lớp đạt ≥ 90 % dòng; 9 lớp đạt 100 %. Branch thấp nhất: `OrderServiceImpl` 46,97 %.

---

## 3. Các đoạn văn bản cần thay trong bản thảo

> Các câu mẫu dưới đây đã khớp 100 % với summary.json / CSV. Khi chèn, nhớ đồng bộ tiêu đề
> bảng và nguồn số liệu (run-06..run-10, không còn run-05).

### 3.1. Mục 3.3 (thiết kế kịch bản)

Thay đoạn mô tả "50 kịch bản ... 180 lượt ... 524 lượt" bằng câu chuẩn:

```text
Đề tài thiết kế 50 kịch bản kiểm thử tiêu biểu cho 12 lớp Service trọng tâm, được trình bày
tại Bảng 3.3. Đây là danh mục minh họa phương pháp thiết kế (phân vùng tương đương, giá trị
biên, bảng quyết định, chuyển trạng thái), không phải tổng số test. Khi triển khai, 12 lớp
Service này có 180 lượt thực thi (148 lượt dùng Mockito, 32 lượt không dùng Mock). Toàn bộ bộ
kiểm thử mặc định của dự án có 524 lượt thực thi và đều đạt theo Surefire.
```

### 3.2. Mục 3.5.2 / 3.5.3 (tốc độ và bảng tổng hợp)

Thay con số A/B cũ (87,07 µs / 1.511,90 µs / 17,37 lần / 94,24 %) bằng số chuẩn:

```text
Trong thực nghiệm A/B cùng nghiệp vụ processPayment, phương án Mockito đạt 94,35 µs mỗi lời
gọi, nhanh hơn 18,43 lần so với phương án dùng Repository thật trên H2 (1.739,11 µs). Mức cải
thiện tốc độ của A so với B là 94,57 % (trung bình 10 lượt chính thức mỗi phương án).
```

### 3.3. Bảng tổng hợp (Bảng 3.6)

Cập nhật các dòng A/B trong bảng tổng hợp thành:

| Nhóm / Nội dung | Kết quả | Nguồn dữ liệu |
|---|---|---|
| A - Mockito | 10 x 500 lời gọi; **94,35 µs/lời gọi**; 7,744 s/lượt Maven | ab2-runs-raw.csv |
| B - Repository thật + H2 | 10 x 500 lời gọi; **1.739,11 µs/lời gọi**; 10.030,6 ms khởi tạo; 21,185 s/lượt | ab2-runs-raw.csv |
| So sánh A/B | Cải thiện **94,57 %**; B chậm hơn **18,43 lần** | bang_doi_chung_ab.csv |

### 3.4. Kết luận (mục 3.5.4 và Chương 4)

Thay mọi chỗ ghi "nhanh hơn 17,37 lần" bằng "nhanh hơn 18,43 lần"; thay "94,24 %" bằng
"94,57 %". Đồng bộ nguồn "run-05" thành "run-06..run-10" (trung bình 5 lượt).

---

## 4. Kiểm chứng

- `python experiment-results/scripts/verify_cross_check.py` -> ALL CROSS-CHECKS PASSED (79 mục).
- Số A/B trong tài liệu này lấy trực tiếp từ `experiment-results/final/bang_doi_chung_ab.csv`
  (per_call_us mean: A=94,347 / B=1739,105; ratio B/A cua hai trung binh=18,433;
  improvement cua hai trung binh=94,575 %).
