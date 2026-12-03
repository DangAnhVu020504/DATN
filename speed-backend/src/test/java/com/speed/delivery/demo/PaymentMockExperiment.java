package com.speed.delivery.demo;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Payment;
import com.speed.delivery.enums.PaymentMethod;
import com.speed.delivery.enums.PaymentStatus;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.PaymentRepository;
import com.speed.delivery.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

/**
 * Thuc nghiem doi chung A/B - Phuong an A.
 *
 * <p>Cung mot phuong thuc nghiep vu {@link PaymentServiceImpl#processPayment} nhu
 * {@link PaymentRealRepositoryExperiment}, nhung Repository duoc thay bang Mockito.
 * Khong khoi tao Spring Context, khong ket noi co so du lieu.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("A/B Experiment - Phuong an A: processPayment voi Mockito")
class PaymentMockExperiment {

    private static final int WARMUP_CALLS = 200;
    private static final int MEASURED_CALLS = 500;
    private static final BigDecimal AMOUNT = new BigDecimal("40000");
    private static final PaymentMethod METHOD = PaymentMethod.CASH;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @BeforeAll
    static void quietServiceLogs() {
        ((Logger) LoggerFactory.getLogger("com.speed.delivery")).setLevel(Level.WARN);
    }

    @Test
    @DisplayName("Do thoi gian 500 lan processPayment voi Repository duoc Mock")
    void processPayment_withMockito() {
        int totalOrders = WARMUP_CALLS + MEASURED_CALLS;
        List<Long> orderIds = LongStream.rangeClosed(1, totalOrders).boxed().toList();
        Map<Long, Order> ordersById = new HashMap<>();
        for (Long orderId : orderIds) {
            ordersById.put(orderId, Order.builder()
                    .id(orderId)
                    .orderCode("AB-" + orderId)
                    .build());
        }

        given(orderRepository.findById(anyLong()))
                .willAnswer(invocation -> Optional.ofNullable(ordersById.get(invocation.getArgument(0))));
        given(paymentRepository.save(any(Payment.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        for (int i = 0; i < WARMUP_CALLS; i++) {
            paymentService.processPayment(orderIds.get(i), AMOUNT, METHOD);
        }

        boolean allReturnedTrue = true;
        long startNs = System.nanoTime();
        for (int i = WARMUP_CALLS; i < totalOrders; i++) {
            allReturnedTrue &= paymentService.processPayment(orderIds.get(i), AMOUNT, METHOD);
        }
        long elapsedNs = System.nanoTime() - startNs;

        assertThat(allReturnedTrue).isTrue();

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        then(paymentRepository).should(times(totalOrders)).save(captor.capture());
        List<Payment> savedPayments = captor.getAllValues();
        assertThat(savedPayments).hasSize(totalOrders);
        assertThat(savedPayments).allSatisfy(payment -> {
            assertThat(payment.getAmount()).isEqualByComparingTo(AMOUNT);
            assertThat(payment.getPaymentMethod()).isEqualTo(METHOD);
            assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
            assertThat(payment.getPaidAt()).isNull();
            assertThat(payment.getTransactionId()).startsWith("TXN-");
        });

        double perCallUs = elapsedNs / 1_000.0 / MEASURED_CALLS;
        System.out.printf(Locale.ROOT,
                "AB_RESULT plan=A run=%s warmup=%d iterations=%d total_ns=%d per_call_us=%.3f context_startup_ms=-1%n",
                System.getProperty("ab.run", "0"), WARMUP_CALLS, MEASURED_CALLS, elapsedNs, perCallUs);
    }
}
