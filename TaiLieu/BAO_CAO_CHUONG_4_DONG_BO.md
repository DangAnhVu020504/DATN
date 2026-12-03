# CHƯƠNG 4 (ĐỒNG BỘ) — KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

> **Phạm vi.** Tài liệu này bổ sung/đồng bộ kết luận Chương 4 theo kết quả thực nghiệm đối chứng
> **50 test Mock vs 50 test No-Mock** (xem `BAO_CAO_CHUONG_3_50_MOCK_50_NOMOCK.md`). Số liệu lấy từ
> `experiment-results/exp50/summary.json`, 5 lượt chạy xen kẽ + 3 báo cáo JaCoCo.
>
> **Phiên bản mã nguồn.** Git `08bc115`, nhánh `version2`. Mã production không thay đổi.

---

## 1. Kết quả cốt lõi của thực nghiệm 50–50

1. **Đủ và ổn định.** 5 lượt mỗi nhóm, đổi thứ tự xen kẽ M→N, N→M, …: cả **10 lượt** đều cho
   **53/53 lượt thực thi đạt (50 test case), 0 thất bại, 0 lỗi, 0 bỏ qua** (mã PR-03 nhân 4 bộ dữ
   liệu). Hai nhóm đối chứng đúng **1–1 theo 50 mã kịch bản** (AU, OR, VO, PR, DR, WA, CU, PM, DI,
   AD, NO, RE); lượt gộp chạy 106/106.

2. **Mock nhanh hơn về tổng thời gian.**
   - Maven `Total time`: Mock **32,53 s** so với No-Mock **45,72 s** → **1,41 lần** (No-Mock chậm hơn
     **28,85 %**).
   - Surefire (chỉ phần chạy test): Mock **8,32 s** so với No-Mock **20,96 s** → **2,52 lần**.
   - **Phần lớn chênh lệch đến từ hạ tầng**, không phải từ thân test: No-Mock phải trả
     **~15,3 s/lượt** để khởi động Spring context và dựng H2. Xét từng test method, trung vị là
     **16 ms (Mock)** so với **25 ms (No-Mock)** — khác biệt nhỏ hơn nhiều.

3. **No-Mock bao phủ mã rộng hơn trên cùng số kịch bản.** Trên 12 lớp Service:
   Line **60,81 % (No-Mock)** so với **55,79 % (Mock)**; Branch 38,61 % so với 37,13 %. Lý do:
   luồng chạy thật đi qua **các collaborator thật** (Pricing, Voucher, Wallet…) nên nhiều nhánh
   được kích hoạt, còn Mock cô lập SUT nên chỉ chạm đúng dòng test trực tiếp gọi.

4. **Mock cô lập lỗi tốt hơn.** Mỗi test Mock chỉ phụ thuộc đúng Depended-On Component đã stub, nên
   khi test đỏ thì lỗi nằm trong SUT; No-Mock kéo theo cả chuỗi bean nên khó khoanh vùng hơn.

5. **Chi phí một lời gọi nghiệp vụ (`processPayment`).** Mock **94,35 µs/lời gọi**, Repository thật
   + H2 **1.739,11 µs/lời gọi** → Mock nhanh hơn **18,43 lần**, cải thiện **94,57 %**. Đồng thời
   No-Mock **kém ổn định hơn** (độ lệch chuẩn 133,7 µs so với 45,4 µs).

---

## 2. Đánh đổi rút ra

| Tiêu chí | Mock (A) | No-Mock (B) | Hàm ý thiết kế |
|---|---|---|---|
| Vòng phản hồi | Nhanh (8,32 s / 50 test) | Chậm (20,96 s / 50 test) | Mock phù hợp vòng lặp phát triển TDD |
| Bao phủ mã | 55,79 % dòng | 60,81 % dòng | No-Mock bắt được nhiều nhánh tích hợp hơn |
| Tính cô lập | Cao | Thấp hơn | Mock dễ định vị lỗi |
| Độ ổn định | Cao | Thấp hơn | Mock cho kết quả lặp lại tốt hơn |
| Chi phí hạ tầng | ~0 | ~15,3 s/lượt | No-Mock trả giá một lần mỗi JVM |

**Kết luận:** hai phương án **bổ trợ** chứ không thay thế nhau. Một chiến lược kiểm thử tốt dùng
**Mock ở tầng unit** để có vòng phản hồi nhanh và cô lập lỗi, đồng thời giữ **một lớp test tích hợp
(Repository + H2)** để xác minh luồng thật và độ bao phủ. Việc "có cần mock hay không" là **quyết
định theo tầng**, không phải lựa chọn loại trừ.

---

## 3. Đoạn kết luận đồng bộ dùng trong Chương 4

```text
Thực nghiệm đối chứng 50–50 (50 test dùng Mock vs 50 test dùng Repository thật + H2) cho thấy:
nhóm Mock chạy nhanh hơn 1,41 lần tổng thời gian Maven (32,53 s so với 45,72 s) và 2,52 lần thời
gian Surefire (8,32 s so với 20,96 s); song phần lớn chênh lệch đến từ việc No-Mock phải khởi động
Spring và H2 (~15,3 s mỗi lượt). Đối với riêng nghiệp vụ processPayment, Mock nhanh hơn 18,43 lần
(94,35 µs so với 1.739,11 µs mỗi lời gọi). Về độ bao phủ, nhóm No-Mock vượt nhóm Mock trên cùng 50
kịch bản (60,81 % so với 55,79 % dòng của 12 lớp Service), phản ánh giá trị của kiểm thử tích hợp
bên cạnh unit test.
```

Các số quy mô bộ mặc định **180 / 524 / 268 / 256** (nguồn run-06..run-10) và micro-benchmark
**18,43 lần / 94,57 %** giữ nguyên; chỉ số 50–50 lấy từ `summary.json` hiện hành.

---

## 4. Hạn chế và hướng phát triển (bổ sung)

- **Hạn chế mới ghi nhận.** Kết quả phụ thuộc môi trường và máy (Windows 11, JDK 21, một máy); nhóm
  No-Mock dùng H2 in-memory nên **không đại diện** cho MySQL thật (không đo locking, isolation,
  câu lệnh SQL đặc thù). Con số 50–50 là so sánh **có kiểm soát trên cùng nghiệp vụ/tầng**, không
  suy rộng cho toàn bộ hệ thống.
- **Hướng phát triển.** (1) Bổ sung Testcontainers + MySQL để kiểm chứng luồng tích hợp thật;
  (2) chạy lặp với **thứ tự test ngẫu nhiên** nhiều vòng để đo độ ổn định của cả hai nhóm;
  (3) mở rộng đối chứng sang các tầng **controller/repository**;
  (4) nghiên cứu tiêu chí hỗ trợ quyết định "khi nào nên mock" theo tầng.

---

## 5. Kiểm chứng

- `python experiment-results/scripts/verify_exp50.py` → **46/46 PASS**.
- Số liệu khớp bản chốt A/B: `experiment-results/final/bang_doi_chung_ab.csv`.
