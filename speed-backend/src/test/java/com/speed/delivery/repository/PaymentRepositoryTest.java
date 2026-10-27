package com.speed.delivery.repository;

import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Payment;
import com.speed.delivery.entity.User;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("PaymentRepository JPA Tests")
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("TC-REPO-PAY-HP-01: Tìm thanh toán theo order id trả đúng bản ghi")
    void findByOrderId_Found() {
        Order order = persistOrder("payment@speed.vn", "ORD-PAY-01");
        Payment saved = paymentRepository.saveAndFlush(EntityFixtures.payment(order));

        assertThat(paymentRepository.findByOrderId(order.getId()))
                .isPresent()
                .get()
                .extracting(Payment::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-PAY-ED-01: Đơn hàng chưa có thanh toán trả Optional rỗng")
    void findByOrderId_Unknown() {
        assertThat(paymentRepository.findByOrderId(999L)).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-PAY-EX-01: Hai thanh toán cùng order vi phạm unique constraint")
    void duplicateOrder_Throws() {
        Order order = persistOrder("duplicate-payment@speed.vn", "ORD-PAY-02");
        paymentRepository.saveAndFlush(EntityFixtures.payment(order));

        assertThatThrownBy(() -> paymentRepository.saveAndFlush(EntityFixtures.payment(order)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Order persistOrder(String email, String orderCode) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        Customer customer = entityManager.persistAndFlush(EntityFixtures.customer(user));
        return entityManager.persistAndFlush(EntityFixtures.order(customer, orderCode));
    }
}
