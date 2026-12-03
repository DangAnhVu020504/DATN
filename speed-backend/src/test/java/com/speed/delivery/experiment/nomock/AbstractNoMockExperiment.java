package com.speed.delivery.experiment.nomock;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lớp cơ sở cho nhóm thực nghiệm KHÔNG dùng Mock (Phương án B).
 *
 * <p>Đặc điểm:</p>
 * <ul>
 *   <li>Nạp toàn bộ Spring Context ({@link SpringBootTest}), profile {@code test}.</li>
 *   <li>Repository thật kết nối H2 in-memory, không dùng Mockito cho các Repository
 *       thuộc phạm vi đối chứng.</li>
 *   <li>{@link Transactional}: mỗi phương thức test chạy trong một giao dịch và rollback
 *       sau khi kết thúc, bảo đảm cách ly dữ liệu giữa các test.</li>
 * </ul>
 *
 * <p>Lưu ý: các dịch vụ hạ tầng ngoài ({@code EmailService}, {@code SMSService},
 * {@code MapService}, {@code FileStorageService}) trong mã nguồn chính vốn đã là no-op
 * (chỉ ghi log), nên thực nghiệm không phát sinh gọi mạng/SMTP thật.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@Transactional
public abstract class AbstractNoMockExperiment {
}
