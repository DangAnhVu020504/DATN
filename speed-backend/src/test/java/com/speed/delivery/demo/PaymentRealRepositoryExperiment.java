package com.speed.delivery.demo;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Payment;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.PaymentMethod;
import com.speed.delivery.enums.PaymentStatus;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.PaymentRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.PaymentServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Thuc nghiem doi chung A/B - Phuong an B.
 *
 * <p>Cung phuong thuc nghiep vu {@link PaymentServiceImpl#processPayment} nhu
 * {@link PaymentMockExperiment}, nhung dung Spring Context, Repository that va H2 in-memory.
 * Thoi gian khoi tao Spring Context duoc ghi nhan rieng voi thoi gian xu ly nghiep vu.</p>
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "logging.level.com.speed.delivery=WARN")
@ActiveProfiles("test")
@Import(PaymentRealRepositoryExperiment.StartupTimingConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("A/B Experiment - Phuong an B: processPayment voi Repository that + H2")
class PaymentRealRepositoryExperiment {

    private static final long CLASS_LOADED_AT = System.nanoTime();
    private static volatile long contextReadyAt;
    private static final int WARMUP_CALLS = 200;
    private static final int MEASURED_CALLS = 500;
    private static final BigDecimal AMOUNT = new BigDecimal("40000");
    private static final PaymentMethod METHOD = PaymentMethod.CASH;

    @Autowired
    private PaymentServiceImpl paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private UserRepository userRepository;

    private final List<Long> orderIds = new ArrayList<>();
    private User user;
    private Customer customer;

    @TestConfiguration
    static class StartupTimingConfig {
        @Bean
        ApplicationListener<ContextRefreshedEvent> contextRefreshedListener() {
            return event -> {
                if (contextReadyAt == 0L) {
                    contextReadyAt = System.nanoTime();
                }
            };
        }
    }

    @BeforeAll
    void prepareDatabaseFixture() {
        ((Logger) LoggerFactory.getLogger("com.speed.delivery")).setLevel(Level.WARN);

        user = userRepository.save(EntityFixtures.user("ab-payment-" + System.nanoTime() + "@speed.vn"));
        customer = customerRepository.save(EntityFixtures.customer(user));

        int totalOrders = WARMUP_CALLS + MEASURED_CALLS;
        List<Order> orders = new ArrayList<>(totalOrders);
        for (int i = 0; i < totalOrders; i++) {
            orders.add(EntityFixtures.order(customer, "AB-" + i));
        }
        orderRepository.saveAll(orders);
        orderIds.addAll(orders.stream().map(Order::getId).toList());
    }

    @Test
    @DisplayName("Do thoi gian 500 lan processPayment voi Repository that tren H2")
    void processPayment_withRealRepository() {
        long contextStartupMs = contextReadyAt == 0L
                ? -1L
                : (contextReadyAt - CLASS_LOADED_AT) / 1_000_000L;

        for (int i = 0; i < WARMUP_CALLS; i++) {
            paymentService.processPayment(orderIds.get(i), AMOUNT, METHOD);
        }

        boolean allReturnedTrue = true;
        long startNs = System.nanoTime();
        for (int i = WARMUP_CALLS; i < orderIds.size(); i++) {
            allReturnedTrue &= paymentService.processPayment(orderIds.get(i), AMOUNT, METHOD);
        }
        long elapsedNs = System.nanoTime() - startNs;

        assertThat(allReturnedTrue).isTrue();
        for (int i = WARMUP_CALLS; i < orderIds.size(); i++) {
            Payment payment = paymentRepository.findByOrderId(orderIds.get(i)).orElseThrow();
            assertThat(payment.getAmount()).isEqualByComparingTo(AMOUNT);
            assertThat(payment.getPaymentMethod()).isEqualTo(METHOD);
            assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
            assertThat(payment.getPaidAt()).isNull();
            assertThat(payment.getTransactionId()).startsWith("TXN-");
        }

        double perCallUs = elapsedNs / 1_000.0 / MEASURED_CALLS;
        System.out.printf(Locale.ROOT,
                "AB_RESULT plan=B run=%s warmup=%d iterations=%d total_ns=%d per_call_us=%.3f context_startup_ms=%d%n",
                System.getProperty("ab.run", "0"), WARMUP_CALLS, MEASURED_CALLS, elapsedNs, perCallUs,
                contextStartupMs);
    }

    @AfterAll
    void cleanUpDatabaseFixture() {
        List<Payment> payments = orderIds.stream()
                .map(paymentRepository::findByOrderId)
                .flatMap(Optional::stream)
                .toList();
        paymentRepository.deleteAll(payments);
        paymentRepository.flush();
        orderRepository.deleteAllByIdInBatch(orderIds);
        customerRepository.delete(customer);
        userRepository.delete(user);
    }
}
