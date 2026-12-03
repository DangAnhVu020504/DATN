package com.speed.delivery.experiment.nomock;

import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Payment;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.PaymentMethod;
import com.speed.delivery.enums.PaymentStatus;
import com.speed.delivery.exception.PaymentFailedException;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.PaymentRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.PaymentServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - PaymentServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code PaymentServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] PaymentServiceImpl - Repository thật + H2")
class PaymentNoMockExperimentTest extends AbstractNoMockExperiment {

    private static final BigDecimal AMOUNT = new BigDecimal("40000");

    @Autowired private PaymentServiceImpl paymentService;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private UserRepository userRepository;

    private Order order;

    @BeforeEach
    void seed() {
        User user = userRepository.save(
                EntityFixtures.user("pm-" + System.nanoTime() + "@speed.vn", "0905555555"));
        Customer customer = customerRepository.save(EntityFixtures.customer(user));
        order = orderRepository.save(EntityFixtures.order(customer, "PM" + System.nanoTime()));
    }

    @Test
    @DisplayName("PM-01: Thanh toán tiền mặt thành công - PENDING, paidAt = null")
    void pm01_processPayment_cashSuccess() {
        boolean result = paymentService.processPayment(order.getId(), AMOUNT, PaymentMethod.CASH);

        assertThat(result).isTrue();
        Payment saved = paymentRepository.findByOrderId(order.getId()).orElseThrow();
        assertThat(saved.getPaymentMethod()).isEqualTo(PaymentMethod.CASH);
        assertThat(saved.getAmount()).isEqualByComparingTo(AMOUNT);
        assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(saved.getPaidAt()).isNull();
        assertThat(saved.getTransactionId()).startsWith("TXN-");
    }

    @Test
    @DisplayName("PM-02: Thanh toán chuyển khoản thành công - COMPLETED, paidAt != null")
    void pm02_processPayment_bankTransferSuccess() {
        boolean result = paymentService.processPayment(
                order.getId(), AMOUNT, PaymentMethod.BANK_TRANSFER);

        assertThat(result).isTrue();
        Payment saved = paymentRepository.findByOrderId(order.getId()).orElseThrow();
        assertThat(saved.getPaymentMethod()).isEqualTo(PaymentMethod.BANK_TRANSFER);
        assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(saved.getPaidAt()).isNotNull();
    }

    @Test
    @DisplayName("PM-03: Thanh toán với số tiền null - PaymentFailedException, không lưu Payment")
    void pm03_processPayment_nullAmount() {
        assertThatThrownBy(() -> paymentService.processPayment(order.getId(), null, PaymentMethod.CASH))
                .isInstanceOf(PaymentFailedException.class);

        assertThat(paymentRepository.findByOrderId(order.getId())).isEmpty();
    }

    @Test
    @DisplayName("PM-04: Hoàn tiền khi không tìm thấy Payment - trả false, không lưu")
    void pm04_refundPayment_notFound() {
        boolean result = paymentService.refundPayment(order.getId());

        assertThat(result).isFalse();
        assertThat(paymentRepository.findByOrderId(order.getId())).isEmpty();
    }
}
