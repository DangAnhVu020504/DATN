package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.request.CreateOrderRequest;
import com.speed.delivery.dto.response.OrderResponse;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Payment;
import com.speed.delivery.entity.User;
import com.speed.delivery.entity.Voucher;
import com.speed.delivery.enums.DiscountType;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.enums.PaymentMethod;
import com.speed.delivery.enums.PaymentStatus;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.PaymentRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.repository.VoucherRepository;
import com.speed.delivery.service.impl.OrderServiceImpl;
import com.speed.delivery.service.impl.PaymentServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - OrderServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code OrderServiceImplTest} (Phương án A - Mock).
 *
 * <p>Phương án B không mock dependency nào: toàn bộ chuỗi
 * DistanceService → PricingService → VoucherService → PaymentService →
 * NotificationService → AuditLogService chạy thật trên H2.</p>
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] OrderServiceImpl - Repository thật + H2")
class OrderNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private OrderServiceImpl orderService;
    @Autowired private PaymentServiceImpl paymentService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private VoucherRepository voucherRepository;
    @Autowired private PaymentRepository paymentRepository;

    private User customerUser;
    private Customer customer;

    @BeforeEach
    void seed() {
        customerUser = EntityFixtures.user(
                "cust-" + System.nanoTime() + "@speed.vn", "0904444444");
        customerUser = userRepository.save(customerUser);
        customer = customerRepository.save(EntityFixtures.customer(customerUser));
    }

    private CreateOrderRequest request() {
        return CreateOrderRequest.builder()
                .pickupAddress("123 Nguyen Hue")
                .pickupContactName("Sender")
                .pickupContactPhone("0901111111")
                .pickupLatitude(10.77).pickupLongitude(106.70)
                .deliveryAddress("456 Le Loi")
                .deliveryContactName("Receiver")
                .deliveryContactPhone("0902222222")
                .deliveryLatitude(10.78).deliveryLongitude(106.71)
                .packageWeight(new BigDecimal("2"))
                .deliveryType("STANDARD")
                .paymentMethod("CASH")
                .build();
    }

    @Test
    @DisplayName("OR-01: Tạo đơn thành công - PENDING, tính giá thật, lưu Payment")
    void or01_createOrder_success() {
        OrderResponse response = orderService.createOrder(customerUser.getEmail(), request());

        assertThat(response.getOrderCode()).startsWith("SPD");
        assertThat(response.getStatus()).isEqualTo("PENDING");
        assertThat(response.getTotalPrice()).isPositive();
        assertThat(orderRepository.findById(response.getId())).isPresent();
        assertThat(paymentRepository.findByOrderId(response.getId())).isPresent();
    }

    @Test
    @DisplayName("OR-02: Tạo đơn - Customer không tồn tại → ResourceNotFoundException")
    void or02_createOrder_customerNotFound() {
        assertThatThrownBy(() -> orderService.createOrder("unknown@speed.vn", request()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("OR-03: Tạo đơn với voucher - giảm giá thật, usedCount tăng")
    void or03_createOrder_withVoucher() {
        Voucher voucher = voucherRepository.save(Voucher.builder()
                .code("SALE20")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(20))
                .maxDiscount(BigDecimal.valueOf(10000))
                .minOrderValue(BigDecimal.ZERO)
                .usageLimit(100)
                .usedCount(0)
                .isActive(true)
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(30))
                .build());

        CreateOrderRequest req = request();
        req.setVoucherCode("SALE20");

        OrderResponse response = orderService.createOrder(customerUser.getEmail(), req);

        assertThat(response.getDiscountAmount()).isPositive();
        assertThat(voucherRepository.findById(voucher.getId()).orElseThrow().getUsedCount())
                .isEqualTo(1);
    }

    @Test
    @DisplayName("OR-04: Tạo đơn - lưu đúng địa chỉ và trạng thái PENDING")
    void or04_createOrder_verifyOrderSaved() {
        OrderResponse response = orderService.createOrder(customerUser.getEmail(), request());

        Order saved = orderRepository.findById(response.getId()).orElseThrow();
        assertThat(saved.getPickupAddress()).isEqualTo("123 Nguyen Hue");
        assertThat(saved.getDeliveryAddress()).isEqualTo("456 Le Loi");
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("OR-05: Hủy đơn đã giao → BadRequestException, Payment không bị hoàn")
    void or05_cancelOrder_alreadyDelivered() {
        Order order = EntityFixtures.order(customer, "SPD" + System.nanoTime());
        order.setStatus(OrderStatus.DELIVERED);
        order = orderRepository.save(order);
        Long orderId = order.getId();
        paymentService.processPayment(orderId, new BigDecimal("40000"), PaymentMethod.BANK_TRANSFER);

        assertThatThrownBy(() -> orderService.cancelOrder(orderId, "reason", customerUser.getId()))
                .isInstanceOf(BadRequestException.class);

        Payment payment = paymentRepository.findByOrderId(orderId).orElseThrow();
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    @DisplayName("OR-06: Lấy đơn khả dụng - gộp PENDING và CONFIRMED")
    void or06_getAvailableOrders_success() {
        orderRepository.save(EntityFixtures.order(customer, "SPDA" + System.nanoTime()));
        Order confirmed = EntityFixtures.order(customer, "SPDB" + System.nanoTime());
        confirmed.setStatus(OrderStatus.CONFIRMED);
        orderRepository.save(confirmed);

        List<OrderResponse> result = orderService.getAvailableOrders();

        assertThat(result).extracting(OrderResponse::getStatus)
                .containsExactly("PENDING", "CONFIRMED");
    }
}
