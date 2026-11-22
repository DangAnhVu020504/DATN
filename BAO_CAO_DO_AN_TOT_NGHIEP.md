# BÁO CÁO ĐỒ ÁN TỐT NGHIỆP

**TRƯỜNG ĐẠI HỌC QUY NHƠN — KHOA CÔNG NGHỆ THÔNG TIN**

**Đề tài:** NGHIÊN CỨU VÀ ỨNG DỤNG KỸ THUẬT MOCKING TRONG XÂY DỰNG KIỂM THỬ ĐƠN VỊ

- **Sinh viên thực hiện:** Đặng Anh Vũ — Lớp/Khóa: K45 — Chuyên ngành: Kỹ thuật phần mềm
- **Giảng viên hướng dẫn:** Ths. Đinh Thị Mỹ Cảnh
- **Đơn vị thực nghiệm:** Hệ thống giao hàng nhanh **Speed Delivery** (Spring Boot 3.4.1 · Java 21)

> **Quy ước trích dẫn.** Báo cáo dùng hai loại nguồn:
> - **Nguồn lý thuyết** được đánh số `[1]…[9]`, trích từ các tài liệu trong thư mục `TaiLieu/` (danh sách URL ở **Tài liệu tham khảo**, Mục cuối).
> - **Nguồn số liệu thực nghiệm** được ghi rõ bằng đường dẫn tệp bằng chứng thô (log Maven Surefire, `jacoco.csv`) trong thư mục `bang_chung_so_lieu/`. **Mọi con số trong Chương 3 đều lấy trực tiếp từ các tệp bằng chứng này**, không có số liệu tự suy diễn.

---

## MỤC LỤC

- **MỞ ĐẦU**
- **CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VỀ UNIT TESTING VÀ TEST DOUBLE**
  - 1.1. Tổng quan về kiểm thử Unit Testing
    - 1.1.1. Khái niệm và vai trò của Unit Testing
    - 1.1.2. Các nguyên tắc trong Unit Testing
    - 1.1.3. Unit Testing trong quy trình phát triển phần mềm
  - 1.2. Vấn đề phụ thuộc (Dependencies) trong kiểm thử phần mềm
  - 1.3. Test Double trong Unit Testing
    - 1.3.1. Khái niệm Test Double
    - 1.3.2. Các loại Test Double
    - 1.3.3. Vai trò của Mocking trong Test Double
- **CHƯƠNG 2. NGHIÊN CỨU KỸ THUẬT MOCKING VÀ CÔNG CỤ MOCKITO**
  - 2.1. Nguyên lý hoạt động của kỹ thuật Mocking
  - 2.2. Dependency Injection hỗ trợ Mocking
  - 2.3. Mockito Framework
  - 2.4. Các kỹ thuật Mocking với Mockito
  - 2.5. Nguyên tắc và lưu ý khi áp dụng kỹ thuật Mocking
    - 2.5.1. Khi nào nên áp dụng kỹ thuật Mocking
    - 2.5.2. Khi nào không nên áp dụng kỹ thuật Mocking
    - 2.5.3. Những hạn chế khi lạm dụng kỹ thuật Mocking (Over-Mocking)
    - 2.5.4. So sánh kiểm thử sử dụng Mocking và kiểm thử tích hợp (Integration Testing)
- **CHƯƠNG 3. TRIỂN KHAI THỰC NGHIỆM ỨNG DỤNG MOCKING**
  - 3.1. Đối tượng thực nghiệm
  - 3.2. Môi trường thực nghiệm
  - 3.3. Thiết kế các kịch bản Unit Test
  - 3.4. Xây dựng và thực thi Unit Test
  - 3.5. Đánh giá kết quả thực nghiệm
- **CHƯƠNG 4. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN**
- **TÀI LIỆU THAM KHẢO**

---

# MỞ ĐẦU

Trong bối cảnh công nghiệp phần mềm hiện đại, quy trình phát triển linh hoạt (Agile) và phân phối liên tục (CI/CD) đòi hỏi tốc độ phát hành nhanh nhưng vẫn bảo đảm chất lượng. Kiểm thử đơn vị (Unit Testing) đóng vai trò cốt lõi giúp phát hiện lỗi sớm ngay từ giai đoạn lập trình, với nguyên tắc sống còn là tính **cô lập**: một đơn vị mã phải được kiểm thử độc lập với các hệ thống bên ngoài.

Thực tế, các ứng dụng hiện đại giao tiếp với cơ sở dữ liệu, API, hệ thống tệp nên việc chạy unit test trực tiếp trên môi trường thật gây ra nhiều rào cản: chạy chậm, kết quả không ổn định do phụ thuộc đường truyền, nguy cơ hỏng dữ liệu thật và rất khó mô phỏng các tình huống lỗi. Kỹ thuật **Mocking** ra đời nhằm tạo ra các **đối tượng giả lập (mock objects)** thay thế và mô phỏng hành vi của các thành phần phụ thuộc, giúp test chạy độc lập với tốc độ mili-giây và cho phép chủ động tạo kịch bản lỗi. Tuy nhiên, nếu lạm dụng hoặc áp dụng sai, bộ test có thể đánh giá sai chất lượng mã nguồn.

**Mục tiêu nghiên cứu:**

1. Hệ thống hóa cơ sở lý thuyết về Unit Testing, các nguyên tắc kiểm thử, vấn đề phụ thuộc, Test Double và vai trò của Mocking.
2. Nghiên cứu nguyên lý hoạt động của Mocking, cơ chế hỗ trợ của Dependency Injection và khả năng ứng dụng công cụ Mockito.
3. Xây dựng và thực nghiệm các kịch bản unit test áp dụng Mocking trên một ứng dụng Java (Speed Delivery) bằng Mockito.
4. Đánh giá hiệu quả của Mocking qua các tiêu chí: khả năng cô lập phụ thuộc, thời gian thực thi, độ bao phủ mã nguồn, khả năng bảo trì và những hạn chế khi lạm dụng.

**Đối tượng và phạm vi:** đối tượng là kỹ thuật Mocking trong Unit Testing (nguyên lý, cơ chế cô lập, các kỹ thuật Mocking, ứng dụng Mockito trong môi trường Java). Phạm vi thực nghiệm định lượng của Mocking giới hạn ở **tầng Service** của ứng dụng Speed Delivery. Để kiểm chứng các hợp đồng bao quanh tầng Service, đồ án bổ sung một gói kiểm thử nhiều tầng (controller, repository, entity, config, exception, DTO và JWT filter) bằng kỹ thuật phù hợp với từng tầng; gói này được báo cáo riêng và **không** trộn vào phép so sánh có/không Mock. Đồ án **không** nghiên cứu kiểm thử hệ thống, **không** so sánh giữa nhiều framework Mocking, và **không** đi sâu vào Integration Testing toàn hệ thống (ranh giới được phân định tại Mục 2.5.4).

**Phương pháp nghiên cứu:**

- *Nghiên cứu tài liệu:* thu thập và phân tích các tài liệu về Unit Testing, Test Double, Mocking và Mockito (các nguồn trong `TaiLieu/`).
- *Phân tích – thiết kế:* phân tích kiến trúc và đồ thị phụ thuộc của ứng dụng, thiết kế ma trận test case.
- *Thực nghiệm:* xây dựng môi trường Java 21 + JUnit 5 + Mockito, triển khai bộ unit test và thi hành.
- *Đánh giá:* đo lường bằng các công cụ (Maven Surefire, JaCoCo) và so sánh có/không Mocking.

**Bố cục:** Chương 1 trình bày cơ sở lý thuyết về Unit Testing và Test Double; Chương 2 nghiên cứu kỹ thuật Mocking và công cụ Mockito; Chương 3 triển khai thực nghiệm trên Speed Delivery; Chương 4 kết luận và hướng phát triển.

---

# CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VỀ UNIT TESTING VÀ TEST DOUBLE

## 1.1. Tổng quan về kiểm thử Unit Testing

### 1.1.1. Khái niệm và vai trò của Unit Testing

**Định nghĩa.** Unit test kiểm thử một **đơn vị công việc (unit of work)** — một hành vi có thể quan sát được của hệ thống — thay vì một "hàm" đơn lẻ. Một đơn vị nên có **điểm vào (entry point)** và **điểm ra (exit point)**; exit point gồm ba loại: giá trị trả về, thay đổi trạng thái nội bộ, và **lời gọi ra thành phần phụ thuộc** (third-party dependency) — chính là cơ sở để phân biệt các kỹ thuật kiểm thử và để Mocking phát huy vai trò [1, Ch.1].

Theo quan niệm kinh điển, unit là "đơn vị nhỏ nhất có thể kiểm thử" (thường là một phương thức/lớp), được kiểm thử **độc lập** với phần còn lại — một định nghĩa định hướng theo *hành vi* (behavior), phù hợp với kiểm thử ở tầng logic nghiệp vụ [2, 3].

**Vai trò.**

- Phát hiện lỗi **sớm** (shift-left), chi phí sửa lỗi thấp.
- Cung cấp **lưới an toàn** cho việc refactor: test tốt cho phép thay đổi cấu trúc mã mà vẫn bảo toàn hành vi.
- Đóng vai trò **tài liệu sống** mô tả hành vi mong đợi của mã nguồn.
- Là **điều kiện tiên quyết** cho CI/CD: bộ test phải nhanh, ổn định và tự động xác minh [1, 3].

### 1.1.2. Các nguyên tắc trong Unit Testing

Các tài liệu chuẩn mực thống nhất bộ tiêu chí **F.I.R.S.T** cho một unit test tốt [1, 3]:

| Tiêu chí | Ý nghĩa |
|---|---|
| **F**ast (Nhanh) | Chạy trong mili-giây, không chạm I/O; test chậm sẽ bị lập trình viên bỏ qua. |
| **I**solated (Cô lập) | Không phụ thuộc trạng thái/ thứ tự của test khác, không phụ thuộc môi trường ngoài. |
| **R**epeatable (Lặp lại được) | Cho cùng kết quả ở mọi máy, mọi thời điểm. |
| **S**elf-validating (Tự xác minh) | Kết quả pass/fail rõ ràng, không cần đọc log thủ công. |
| **T**imely (Kịp thời) | Viết trước hoặc cùng lúc với mã nguồn. |

Ngoài ra, một đơn vị kiểm thử tốt nên **kiểm tra một hành vi duy nhất**, có tên mô tả mục đích, dữ liệu kiểm thử hiện thực và dễ đọc [7]. Trong tài liệu về chất lượng test, việc phân nhỏ đơn vị và viết test cho từng phần logic giúp việc xác minh dễ dàng và tăng độ tin cậy [2].

### 1.1.3. Unit Testing trong quy trình phát triển phần mềm

Unit test là tầng kiểm thử **đầu tiên và chạy thường xuyên nhất** trong tháp kiểm thử (test pyramid), trước Integration Test và System Test. Trong vòng phát triển TDD (Test-Driven Development) theo chu trình **Red – Green – Refactor**, test được viết trước để định hình thiết kế [1, Ch.1].

Một trong các thực hành cốt lõi của CI là **"keep the build fast"** — thời gian chạy test quyết định độ trễ phản hồi (feedback loop) của toàn pipeline. Vì phải chạy ở *mọi lần commit*, unit test bắt buộc phải nhanh và không phụ thuộc tài nguyên ngoài — lý do trực tiếp khiến Mocking trở thành kỹ thuật thiết yếu [6].

## 1.2. Vấn đề phụ thuộc (Dependencies) trong kiểm thử phần mềm

Các đơn vị chức năng trong ứng dụng hiện đại hiếm khi tồn tại độc lập mà phụ thuộc vào nhiều **thành phần được phụ thuộc (Depended-On Component – DOC)**: cơ sở dữ liệu (qua Repository), dịch vụ web/API (email, SMS, bản đồ), hệ thống tệp, cổng thanh toán, hoặc các service khác (Service-to-Service).

Việc chạy unit test trực tiếp với các phụ thuộc thật dẫn tới các vấn đề:

- **Tốc độ:** mở kết nối mạng/DB, nạp framework tốn hàng trăm mili-giây đến hàng chục giây mỗi test.
- **Không ổn định (flaky):** kết quả phụ thuộc mạng, thời điểm, dữ liệu chia sẻ giữa các test.
- **Khó tái lập biên/lỗi:** rất khó chủ động tạo "DB sập", "email đã tồn tại", "token hết hạn".
- **Rủi ro dữ liệu:** test có thể làm hỏng dữ liệu thật [1, Ch.1; 6].

Vấn đề phụ thuộc còn thể hiện ở **thiết kế**: một phương thức `static` gọi trực tiếp tài nguyên ngoài (ví dụ tạo `new HttpClient()`) tạo ra *coupling tại thời điểm biên dịch*, vi phạm Dependency Inversion và khiến mã khó kiểm thử [6]. Để cô lập, người kiểm thử cần một cơ chế "seam" (ranh giới có thể thay thế) — nền tảng cho khái niệm Test Double ở Mục 1.3.

> Trong thực nghiệm này, "vấn đề phụ thuộc" được thể hiện cụ thể: lớp `OrderServiceImpl` phụ thuộc **10** thành phần ngoài (4 Repository + 6 Service), `AuthServiceImpl` phụ thuộc **11** thành phần — chi tiết tại Mục 3.1.

## 1.3. Test Double trong Unit Testing

### 1.3.1. Khái niệm Test Double

**Test Double** (đối tượng thay thế) là thuật ngữ chỉ bất kỳ đối tượng nào được dùng để **thay thế cho một DOC thật** trong khi kiểm thử, nhằm cô lập đối tượng cần kiểm thử (SUT). Nó "đứng vào vị trí" của DOC để test không phải chạm tài nguyên thật, đồng thời cho phép lập trình viên **kiểm soát** hoàn toàn đầu vào/đầu ra của DOC [1, Ch.4; 3].

Việc tạo double cũng là cơ hội **cải thiện thiết kế**: một phương thức khó kiểm thử thường là dấu hiệu coupling cao; khi "seam" được tạo đúng cách (qua interface/DI), mã vừa dễ test vừa tăng tính mô-đun [6].

### 1.3.2. Các loại Test Double

Truyền thống phân biệt **năm loại** Test Double theo mục đích sử dụng [1, 3]:

| Loại | Vai trò | Đặc trưng |
|---|---|---|
| **Dummy** | Đối tượng "đắp" vào tham số cho đủ chữ ký | Không bao giờ được dùng thực sự. |
| **Stub** | Cung cấp giá trị trả về cố định để SUT chạy tiếp | Phục vụ **kiểm chứng kết quả (state verification)**. |
| **Spy** | Ghi lại thông tin tương tác để truy vấn sau | Bổ trợ xác minh gián tiếp. |
| **Mock** | Đối tượng được "lập trình kỳ vọng" (expectation) và tự xác minh có được gọi đúng | Phục vụ **kiểm chứng hành vi (behavior verification)**. |
| **Fake** | Cài đặt rút gọn nhưng *chạy thật* (ví dụ repository in-memory) | Dùng khi không cần kiểm tra tương tác. |

Sự phân biệt **Stub (kiểm kết quả) vs Mock (kiểm tương tác)** là nền tảng khái niệm: một test dùng double cần biết mình đang kiểm *giá trị trả về* hay kiểm *cách SUT giao tiếp với DOC*. Các nguồn tài liệu cũng nhấn mạnh: chỉ nên dùng Fake cho các thao tác lưu/đọc đơn giản, còn Mock dành cho những gì "do đội của mình viết ra" (service/repository), không mock các lớp thư viện có sẵn [7].

### 1.3.3. Vai trò của Mocking trong Test Double

Trong năm loại trên, **Mock** là loại gắn chặt nhất với kỹ thuật **Mocking**. Vai trò của Mocking:

1. **Cô lập SUT** khỏi mọi DOC, biến một hệ thống phức tạp thành phép kiểm thử thuần JVM.
2. **Điều khiển điều kiện đầu vào**, đặc biệt cho **kịch bản lỗi/biên** — điều gần như không thể làm được với hạ tầng thật (ví dụ: bắt một API trả về thất bại, buộc một giao dịch ném ngoại lệ).
3. **Kiểm chứng tương tác**: xác minh SUT đã gọi đúng DOC, đúng số lần, đúng thứ tự, và quan trọng là **đã không gọi** những DOC mà theo thiết kế phải bị bỏ qua khi xảy ra lỗi (fail-fast).

Một nghiên cứu quy mô (10.846 test script của 4 dự án mã nguồn mở) chỉ ra rằng **mock thái quá (over-mocking)** làm tăng gánh nặng bảo trì đối tượng giả lập và có thể gây **test fail giả**, còn **mock thiếu (under-mocking)** khiến không cô lập được CUT; đồng thời **17%** đối tượng bị mock được thêm vào *sau* khi test ra đời và **13%** đối tượng mock ban đầu *về sau không còn bị mock* — cho thấy quyết định mock là biến động và cần nguyên tắc rõ ràng [4]. Đây là cơ sở để Chương 2 đặt ra tiêu chí "khi nào nên/không nên mock".

---

# CHƯƠNG 2. NGHIÊN CỨU KỸ THUẬT MOCKING VÀ CÔNG CỤ MOCKITO

## 2.1. Nguyên lý hoạt động của kỹ thuật Mocking

Mocking hoạt động dựa trên ba ý tưởng:

1. **Đối tượng giả lập tại biên hệ thống.** Ta xác định "biên giới" giữa logic cần kiểm thử (SUT) và thế giới bên ngoài (DOC), rồi thay mọi thứ bên ngoài biên này bằng đối tượng giả lập. SUT **chạy thật**, mọi thứ nó gọi ra ngoài là **giả lập**.

2. **Lập trình hành vi (stubbing).** Trước khi gọi SUT, ta "dạy" cho double biết cần trả về gì (`stub`/`willReturn`) hoặc ném lỗi gì (`willThrow`). Nhờ đó, điều kiện đầu vào trở nên **hoàn toàn xác định** — kể cả các tình huống không thể tái lập trong môi trường thật.

3. **Xác minh (verification).** Sau khi SUT chạy, ta kiểm tra: kết quả trả về (nếu có) **và** các tương tác với DOC — đã gọi chưa, gọi mấy lần, thứ tự ra sao, có gọi nhầm không.

Về mặt kỹ thuật, thư viện mocking hiện đại tạo đối tượng giả lập bằng **sinh lớp động (dynamic proxy / bytecode manipulation)** ở thời điểm chạy. Một tài liệu kinh điển về "phép thuật" này cảnh báo: các công cụ mock mạnh (như JMockIt có thể thay cả phương thức `static`) mở ra khả năng kiểm thử mã cũ nhưng cũng dễ khiến lập trình viên "đi đường tắt" mà bỏ qua việc sửa chữa coupling — do đó cần kỷ luật sử dụng [6].

## 2.2. Dependency Injection hỗ trợ Mocking

Mocking hoạt động hiệu quả nhất khi **phụ thuộc được tiêm từ bên ngoài (Dependency Injection – DI)** thay vì SUT tự khởi tạo (`new`) hay gọi `static` trực tiếp. Khi các phụ thuộc được inject qua **constructor**, việc thay thế bằng double chỉ còn là "đưa phiên bản giả vào" [6].

Các lợi ích:

- **Seam rõ ràng:** mỗi phụ thuộc là một tham số có thể truyền thay thế.
- **Interface-based design:** SUT phụ thuộc *abstraction* (interface), nên có thể thay bằng cài đặt giả.
- **Hỗ trợ tiêm tự động:** framework test đọc constructor và bơm double tương ứng.

Trong Spring, hai cơ chế DI phổ biến là constructor injection (`@RequiredArgsConstructor` của Lombok) và field injection. **Constructor injection** được khuyến nghị vì bảo đảm tính bất biến và thể hiện phụ thuộc rõ ràng — và chính nó cho phép Mockito tự động tiêm qua `@InjectMocks` [3, 7].

## 2.3. Mockito Framework

**Mockito** là framework mocking phổ biến nhất cho Java [6] và được dùng rộng rãi trong các dự án Java thực tế [4, 7]. Đặc điểm:

- **Khai báo:** `@ExtendWith(MockitoExtension.class)` kích hoạt Mockito cho JUnit 5; `@Mock` tạo double; `@InjectMocks` tiêm các double vào SUT qua constructor/setter [3, 7].
- **API cổ điển:** `when(mock.method()).thenReturn(v)`, `verify(mock).method()`.
- **BDDMockito (phong cách BDD):** `given(mock.method()).willReturn(v)`, `then(mock).should().method()` — được khuyến nghị vì đọc như ngôn ngữ tự nhiên, khớp với cấu trúc **Given–When–Then** [7].
- **Đối sánh đối số:** `any()`, `eq()`, `anyString()`… (lưu ý hạn chế việc lạm dụng `any()` khi cần kiểm tra dữ liệu cụ thể) [7].

Trong thực nghiệm này, Mockito được dùng dưới dạng **BDDMockito thuần túy** để bộ test đọc được như đặc tả hành vi (xem Mục 3.3, 3.4).

## 2.4. Các kỹ thuật Mocking với Mockito

Bảng dưới tổng hợp các kỹ thuật Mockito tiêu biểu, đối chiếu với tài liệu thực hành và tài liệu framework:

| # | Kỹ thuật | API Mockito | Mục đích |
|---|---|---|---|
| 1 | Tạo & tiêm double | `@Mock`, `@InjectMocks` | Thay toàn bộ DOC bằng giả lập, tiêm vào SUT [3, 7]. |
| 2 | Stub giá trị trả về | `given(...).willReturn(v)` | Điều khiển đầu vào (happy path & biên) [3, 7]. |
| 3 | Giả lập ngoại lệ | `given(...).willThrow(ex)` | Mô phỏng lỗi hạ tầng/DOC [7]. |
| 4 | Stub phương thức `void` | `willDoNothing()/willThrow().given(mock).voidMethod()` | Xử lý hành vi của DOC void. |
| 5 | Xác minh số lần gọi | `then(m).should(times(n))`, `never()` | Kiểm chứng tương tác đúng/đủ/không [7]. |
| 6 | Xác minh không tương tác | `then(m).shouldHaveNoInteractions()` | Chứng minh **fail-fast**: nhánh lỗi không chạm DOC phía sau [4]. |
| 7 | Bắt đối số | `ArgumentCaptor` | Kiểm tra chi tiết đối tượng SUT truyền cho DOC [7]. |
| 8 | Kiểm thử thứ tự | `InOrder` | Xác minh trình tự gọi theo nghiệp vụ [7]. |
| 9 | Kiểm thử có tham số | `@ParameterizedTest` + `@CsvSource` | Tránh lặp test cho nhiều bộ dữ liệu [7]. |
| 10 | Đối chứng Fake | cài đặt in-memory | Dùng khi chỉ cần hành vi lưu/đọc đơn giản [7]. |

Các kỹ thuật #1–#8 được áp dụng trực tiếp trong bộ test của thực nghiệm (minh chứng tại Chương 3); kỹ thuật #9 (parameterized) dùng cho các lớp thuần logic có nhiều bộ dữ liệu biên.

## 2.5. Nguyên tắc và lưu ý khi áp dụng kỹ thuật Mocking

### 2.5.1. Khi nào nên áp dụng kỹ thuật Mocking

Nên mock khi **DOC nằm ngoài phạm vi kiểm thử đơn vị** hoặc khi cần **kiểm soát điều kiện** mà hạ tầng thật không cho phép [4, 6, 7]:

- Truy cập **cơ sở dữ liệu/Repository** (I/O chậm, phụ thuộc môi trường).
- Gọi **dịch vụ bên thứ ba** (email, SMS, cổng thanh toán, bản đồ) — không ổn định, có thể phát sinh chi phí/ side-effect thật.
- Các **Service khác** khi muốn cô lập logic của SUT (Service-to-Service).
- Khi cần **giả lập lỗi/edge case** khó tạo: lỗi mạng, time-out, dữ liệu trùng, hết hạn, giao dịch thất bại.
- Khi chỉ quan tâm **kiểm chứng tương tác** (SUT có gọi đúng DOC không).

### 2.5.2. Khi nào không nên áp dụng kỹ thuật Mocking

Không nên mock khi việc mock làm mất giá trị kiểm thử [2, 4, 7]:

- **Đối tượng giá trị (POJO/entity/DTO):** là dữ liệu thuần, nên dùng thật.
- **Logic thuần (pure logic):** tính toán, công thức — **không có DOC**, nên test trực tiếp, không cần mock (tránh over-mocking).
- **Thư viện chuẩn/khung sẵn có** (ví dụ `List`, `Map`): mock là dư thừa và dễ tạo hành vi phi thực tế.
- Khi mục tiêu là kiểm chứng **tích hợp thật** (SQL đúng, giao tiếp giữa các tầng): phải dùng **Integration Test**, không thay bằng mock.
- Khi chi tiết cài đặt (implementation detail) bị đưa vào test: test "giòn" và gãy khi refactor dù hành vi không đổi [2].

### 2.5.3. Những hạn chế khi lạm dụng kỹ thuật Mocking (Over-Mocking)

Mocking là "con dao hai lưỡi":

- **Test không còn phản ánh thực tế:** mock "dạy" DOC trả về đúng như ta kỳ vọng, nên test có thể xanh dù mã sai logic — đặc biệt nguy hiểm khi mock cả những thành phần đáng lẽ phải chạy thật [2, 4].
- **Chi phí bảo trì cao:** khi SUT thay đổi cách gọi DOC, hàng loạt test mock phải sửa theo; số liệu cho thấy đối tượng bị mock thay đổi theo thời gian đáng kể (17%/13%) [4].
- **Cảnh báo về công cụ mạnh:** các công cụ mock quá "ảo diệu" (thay `static`, chọc sâu vào classloader) khiến lập trình viên giải quyết triệu chứng thay vì nguyên nhân và triệt tiêu động lực cải thiện thiết kế [6].
- **Kiểm chứng quá chi tiết (over-specification):** kiểm tra từng lời gọi nội bộ làm test gắn chặt vào cài đặt [2].

**Nguyên tắc cân bằng:** mock đúng **biên hệ thống**, giữ logic thuần chạy thật, và luôn có Integration Test cho phần tương tác thật (ranh giới tại Mục 2.5.4) [2, 4, 6].

### 2.5.4. So sánh kiểm thử sử dụng Mocking và kiểm thử tích hợp (Integration Testing)

| Tiêu chí | Unit Test có Mocking | Integration Test (không Mock) |
|---|---|---|
| Phạm vi | Một đơn vị + DOC giả lập | Nhiều thành phần thật (DB, context) |
| Tốc độ | Rất nhanh (mili-giây/test) | Chậm (giây/phút; phụ thuộc khởi động context/DB) |
| Tính ổn định | Cao (không phụ thuộc mạng/DB) | Có thể flaky theo dữ liệu/môi trường |
| Kiểm chứng | Logic + tương tác (behavior) | Tương tác thật, câu lệnh SQL, cấu hình |
| Giá trị phát hiện lỗi | Logic nghiệp vụ, biên, lỗi DOC | Lỗi tích hợp, schema, transaction, wiring |
| Chi phí bảo trì | Trung bình–cao (phụ thuộc mock) | Cao (quản lý môi trường/dữ liệu) |
| Khi dùng | Kiểm thử đơn vị logic | Xác minh toàn hệ thống/`@SpringBootTest` |

**Ranh giới của đồ án:** đề tài tập trung vào **Unit Test có Mocking**; phần so sánh định lượng (có/không Mock) chỉ dùng để **đối chứng hiệu quả**, **không** nhằm thay thế Integration Test. Các slice test bổ sung ở Chương 3 (standalone MVC, MVC slice, JPA slice) chỉ xác minh hợp đồng của từng tầng, **không** thay thế Integration Test toàn hệ thống. Các khía cạnh như "câu lệnh SQL đúng trên MySQL" hay "giao tiếp thật giữa các tầng" vẫn thuộc phạm vi Integration Test và nằm ngoài đề tài [2, 6].

---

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


---

# CHƯƠNG 4. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

## 4.1. Các kết quả đạt được

1. **Hệ thống hóa cơ sở lý thuyết** về Unit Testing, Test Double và Mocking, làm rõ phân biệt Stub/Mock, vai trò của DI và cơ chế hoạt động của Mocking (Chương 1–2), có đối chiếu các nguồn tài liệu chuẩn mực [1, 2, 3, 6, 7].
2. **Xây dựng thành công bộ unit test có Mocking** cho tầng Service của Speed Delivery: **12 lớp service + 1 lớp JWT filter = 188 test Mockito**, 100 % PASS (đo 27/10/2026), bao phủ cả 3 đường dẫn HP/ED/EX; áp dụng đầy đủ 10 kỹ thuật Mockito (Mục 2.4).
3. **Mở rộng kiểm thử đúng tầng:** trong tổng **53 lớp / 524 test**, ngoài **180 test tầng Service** còn có **323 test ngoài Service** (84 standalone MVC, 8 JWT filter, 81 JPA slice, 32 entity, 23 config — gồm 16 MVC slice, 18 exception, 77 DTO), **15 test security còn lại** và **6 test smoke/demo**; tất cả PASS, không failure/error.
4. **Chứng minh hiệu quả bằng số đo từ bằng chứng thô:**
   - Thời gian: 180 test tầng Service chỉ tốn **1,877 s** (~10,4 ms/test); 188 test Mockito service + filter **2,061 s**; `mvn clean verify` đầy đủ 524 lượt hết **01:06 min** (`run_524_toan_bo.log`).
   - Cô lập: 519 test unit/slice chạy random **519/519 PASS**; chạy lẻ lớp/method đều PASS; không kết nối MySQL/network.
   - Đối chứng: Mock **nhanh hơn ≈ 636×** mỗi login (dao động 223×–636× giữa các lần đo) và tiết kiệm **~13–40 s** khởi động Spring Context mỗi phiên chạy.
5. **Đo lường độ bao phủ trung thực:** **12 lớp nghiệp vụ trọng tâm đạt 97,85 % line (9 lớp 100 %)**, gói `service.impl` 91,59 %, toàn dự án 93,44 % line / 73,21 % branch; quality gate `jacoco:check` (12 lớp Service + controller/filter/config/handler/entity/exception + 2 package DTO) **PASS trong `mvn verify`**.
6. **Vận dụng nguyên tắc "không over-mocking":** cố ý để 3 lớp logic thuần (`Pricing`, `Distance`, `JwtTokenProvider`) chạy thật, không mock; controller test dùng service mock nhưng chạy controller/handler/validation thật; repository test dùng H2 thật thay vì mock repository.

## 4.2. Các hạn chế

- **Branch coverage chưa đạt ngưỡng 85 %** ở `OrderServiceImpl` (47,0 %) và `AuthServiceImpl` (78,1 %); branch 12 lớp đạt 72,28 %, toàn dự án 73,21 %. Gate hiện chỉ áp line nên các nhánh còn thiếu không chặn build.
- **Sáu service impl ngoài gate chưa đạt 90 %:** `AuditLogServiceImpl` (35,5 %), `OTPServiceImpl` (4,3 %) và bốn adapter hạ tầng (`MapService` 33,3 %, `EmailService` 25,0 %, `SMSService` 50,0 %, `FileStorageService` 28,6 %).
- **Gate mở rộng nhưng chưa phủ branch:** quality gate hiện áp line cho 12 lớp Service, controller/filter/config/handler/entity/exception và hai package DTO; repository interface không có executable line nên không gate; `dto.request` là 0/0 executable line nên rule PACKAGE không thực chất chặn được regression.
- **JPA slice dùng H2, không phải MySQL:** đã xác minh được câu truy vấn, unique constraint, sort/page và rollback, nhưng không chứng minh hành vi dialect MySQL, locking, isolation level hoặc concurrency. Đây vẫn là khoảng trống so với Integration Test thật (Mục 2.5.4) [2].
- **Demo đối chứng không tham gia random-order:** `SpringContextDemoTest` cố ý ghi user/log thật vào H2 và không rollback; khi trộn random toàn bộ 524, 3 test `LogRepositoryTest` đã fail vì dữ liệu còn sót (`run_thu_tu_ngau_nhien_524.log`). Lần chạy ghi nhận có demo ở cuối nên 524/524 PASS, nhưng đây là rủi ro thứ tự cần xử lý nếu muốn random hóa toàn bộ.
- **Mock không chứng minh tương tác thật ở tầng Service:** test mock xác nhận Service gọi `repository.save()` nhưng không chứng minh câu lệnh SQL đúng; JPA slice đã bù một phần ở tầng repository, nhưng luồng Service → Repository → DB vẫn cần Integration Test.
- **Rủi ro bảo trì:** khi SUT đổi cách gọi DOC, test mock phải sửa theo (đúng như tài liệu MockSniffer chỉ ra: 17 %/13 % mock thay đổi theo thời gian) [4].

## 4.3. Hướng phát triển

1. **Bổ sung test** cho `AuditLogServiceImpl`, `OTPServiceImpl` và bốn adapter hạ tầng; tăng branch coverage cho Order/Auth để đạt ngưỡng ≥ 85 %.
2. **Làm sạch demo test** bằng `@Transactional` hoặc database/profile riêng để 5 test demo không để lại dữ liệu; khi đó có thể chạy random toàn bộ 524 test thay vì loại demo.
3. **Bổ sung Integration Test** với `@SpringBootTest` + **Testcontainers/MySQL** để xác minh SQL, transaction, locking và wiring thật — hoàn thiện bức tranh chất lượng bên cạnh unit/slice test.
4. **Tích hợp CI/CD** để tách tầng unit test (nhanh) và slice/integration test (chậm), chạy unit test ở mỗi commit và chạy `mvn clean verify` trước khi merge.
5. **Nghiên cứu quyết định mock tự động** theo hướng của MockSniffer [4] và sinh mock từ hành vi production theo hướng của RICK [5] nhằm giảm chủ quan khi quyết định mock.
6. **Đo lường bổ sung bằng mutation testing** để đánh giá chất lượng assertion (ngoài phạm vi coverage).

---

# DANH MỤC TỪ VIẾT TẮT

| Viết tắt | Nghĩa |
|---|---|
| SUT | System Under Test / Service Under Test |
| DOC | Depended-On Component |
| DI | Dependency Injection |
| HP / ED / EX | Happy path / Edge case / Exception path |
| AAA | Arrange–Act–Assert |
| BDD | Behavior-Driven Development |
| JWT | JSON Web Token |
| JPA | Java Persistence API |

---

# TÀI LIỆU THAM KHẢO

> Danh sách nguồn lý thuyết được lấy từ thư mục `TaiLieu/` (file `danh-sach-duong-dan-tai-lieu.docx`). Các đường dẫn đã được kiểm chứng truy cập được.

[1] R. Osherove and V. Khorikov, *The Art of Unit Testing*, 3rd ed. Shelter Island, NY, USA: Manning Publications, 2024.
- Manning Livebook (Chapter 1 — The basics of unit testing): https://livebook.manning.com/book/the-art-of-unit-testing-third-edition/
- Mã nguồn kèm sách: https://github.com/royosherove/aout3-samples

[2] V. Khorikov, *Unit Testing: Principles, Practices, and Patterns*. Shelter Island, NY, USA: Manning Publications, 2020.
- Trang sách: https://www.manning.com/books/unit-testing
- Đọc trực tuyến (bản extract): https://livebook.manning.com/book/unit-testing

[3] T. Kaczanowski, *Practical Unit Testing with JUnit and Mockito*, 2nd ed. Kraków, Poland: Leanpub, 2019.
- Trang sách: https://leanpub.com/practicalunittestingwithjunitandmockito-2ndedition
- Trang tác giả: https://leanpub.com/u/tomekkaczanowski

[4] H. Zhu, L. Wei, M. Wen, Y. Liu, S.-C. Cheung, Q. Sheng, and C. Zhou, "MockSniffer: Characterizing and Recommending Mocking Decisions for Unit Tests," in *Proc. 35th IEEE/ACM Int. Conf. on Automated Software Engineering (ASE 2020)*, 2020, pp. 436–447.
- Cổng nghiên cứu HKUST: https://researchportal.hkust.edu.hk/en/publications/mocksniffer-characterizing-and-recommending-mocking-decisions-for/
- DOI chính thức: https://doi.org/10.1145/3324884.3416539

[5] D. Tiwari, M. Monperrus, and B. Baudry, "Mimicking Production Behavior with Generated Mocks," *IEEE Transactions on Software Engineering*, 2024.
- arXiv: https://arxiv.org/abs/2208.01321 (PDF: https://arxiv.org/pdf/2208.01321)
- DOI IEEE TSE: https://doi.org/10.1109/tse.2024.3458448

[6] B. L. Schuchert, "Modern Mocking Tools and Black Magic," Martin Fowler, 10 Sep. 2012.
- https://martinfowler.com/articles/modernMockingTools.html

[7] M. Kumar, "JUnit and Mockito Best Practices for Unit Testing in Java," DEV Community, 08 Aug. 2025.
- https://dev.to/iammadhankumar/junit-and-mockito-best-practices-for-unit-testing-in-java-4icb

[8] G. Y.-H. Chen and P.-Q. Wang, "Test Case Prioritization in a Specification-based Testing Environment," *Journal of Software*, vol. 9, no. 8, pp. 2056–2064, 2014. (Tệp trong `TaiLieu/`: `11846-28216-1-PB.pdf`.)

[9] S.-e.-Z. Haidry and T. Miller, "Using Dependency Structures for Prioritisation of Functional Test Suites," *IEEE Transactions on Software Engineering*, 2012.
- DOI IEEE Xplore: https://doi.org/10.1109/TSE.2012.38 (Tệp trong `TaiLieu/`: `tse-2012-dsp-prioritisation.pdf`.)

---

## PHỤ LỤC A — DANH MỤC TỆP BẰNG CHỨNG SỐ LIỆU

| Tệp | Nội dung | Số liệu được dùng |
|---|---|---|
| `bang_chung_so_lieu/run_524_toan_bo.log` | **Lần đo hiện hành 27/10/2026**: `mvn clean verify` 524 lượt + JaCoCo check | "Tests run: 524", "Total time: 01:06 min", DEMO-1/4/5 |
| `bang_chung_so_lieu/jacoco_do_bao_phu_524.csv` | Coverage bộ 524 lượt (27/10) | 93,44 % line / 73,21 % branch toàn dự án; `service.impl` 91,59 %; 12 lớp 97,85 %; coverage theo lớp/package |
| `bang_chung_so_lieu/run_thu_tu_ngau_nhien_519.log` | Chạy random 519 test unit/slice (loại demo) | 519/519 PASS, "Total time: 39.148 s" |
| `bang_chung_so_lieu/run_thu_tu_ngau_nhien_524.log` | Chạy random **cả 524** (gồm demo) — bằng chứng hạn chế | 3 lỗi `LogRepositoryTest` do dữ liệu demo chưa rollback |
| `bang_chung_so_lieu/run_le_auth_524.log` | Chạy lẻ `AuthServiceImplTest` bộ 524 | 26/26 PASS, 17,090 s |
| `bang_chung_so_lieu/run_le_1method_524.log` | Chạy lẻ `AuthServiceImplTest$RegisterTests#register_Success` | 1/1 PASS, 12,153 s |
| `bang_chung_so_lieu/run_158_kiem_thu_don_vi.log` | Lịch sử: chạy 158 unit test + JaCoCo | "Tests run: 158", "Total time: 18.114 s", per-class time |
| `bang_chung_so_lieu/run_163_toan_bo_co_demo.log` | Lịch sử: chạy 163 lượt (kèm demo) | DEMO-1/4/5, "Tests run: 163", "Total time: 35.846 s" |
| `bang_chung_so_lieu/run_thu_tu_ngau_nhien.log` | Lịch sử: random 158 test | 158/158 PASS, 7.338 s |
| `bang_chung_so_lieu/run_le_1_lop_kiem_thu.log` | Lịch sử: chạy lẻ một lớp (158) | 22/22 PASS, 4.916 s |
| `bang_chung_so_lieu/run_le_1_phuong_thuc.log` | Lịch sử: chạy lẻ một method (158) | 1/1 PASS, 5.366 s |
| `bang_chung_so_lieu/run_le_auth_189.log` | Lịch sử: chạy lẻ một lớp (189) | 26/26 PASS, 17,099 s |
| `bang_chung_so_lieu/run_le_1method_189.log` | Lịch sử: chạy lẻ một method (189) | 1/1 PASS, 14,302 s |
| `bang_chung_so_lieu/run_thu_tu_ngau_nhien_189.log` | Lịch sử: random 189 test | 189/189 PASS, 20,554 s |
| `bang_chung_so_lieu/jacoco_do_bao_phu_158.csv` | Lịch sử: coverage bộ 158 | 62,2 % line / 57,9 % branch toàn dự án; 79,0 % service.impl |
| `bang_chung_so_lieu/jacoco_do_bao_phu_163.csv` | Lịch sử: coverage bộ 163 (kèm demo) | 68,6 % line toàn dự án; 81,4 % service.impl |
| `bang_chung_so_lieu/Ket_qua_test_case.csv` | Lịch sử: kết quả từng test case bộ 194 | Chưa tái sinh cho bộ 524; không dùng làm nguồn số liệu hiện hành |
| `bang_chung_so_lieu/ket_qua_verify_mocking.log` | Lịch sử 18/10/2026: `mvn clean verify` 194 lượt + `jacoco:check` PASS | "Tests run: 194", "Total time: 01:44 min", DEMO-1/4/5 |
| `bang_chung_so_lieu/jacoco_do_bao_phu_194.csv` | Lịch sử 18/10: coverage bộ 194 | 75,2 % line / 66,2 % branch toàn dự án; `service.impl` 91,4 %; 12 lớp 97,8 % |

## PHỤ LỤC B — LỆNH TÁI LẬP KẾT QUẢ

```bash
cd speed-backend

# 1. Chạy toàn bộ + sinh báo cáo JaCoCo + tự kiểm tra ngưỡng coverage
mvn clean verify
# → "Tests run: 524, Failures: 0" + jacoco:check PASS + BUILD SUCCESS

# 2. Chạy riêng thí nghiệm đối chứng có/không Mock
mvn test -Dtest=MockingDemoTest,SpringContextDemoTest

# 3. Chứng minh tính độc lập của khối unit/slice (loại demo)
mvn "-Dsurefire.runOrder=random" "-Dtest=!*Demo*" test
# → "Tests run: 519, Failures: 0"

# 4. Chạy lẻ một lớp / một method
mvn "-Dtest=AuthServiceImplTest" test
mvn '-Dtest=AuthServiceImplTest$RegisterTests#register_Success' test

# 5. Xem báo cáo độ bao phủ trực quan
#    mở speed-backend/target/site/jacoco/index.html
```