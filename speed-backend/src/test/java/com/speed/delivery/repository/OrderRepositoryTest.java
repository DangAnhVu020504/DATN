package com.speed.delivery.repository;

import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("OrderRepository JPA Tests")
class OrderRepositoryTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-ORD-HP-01: Tìm đơn hàng theo mã trả đúng bản ghi")
    void findByOrderCode_Found() {
        Customer customer = persistCustomer("order-code@speed.vn");
        Order saved = persistOrder(customer, "ORD-001", null);

        assertThat(orderRepository.findByOrderCode("ORD-001"))
                .isPresent()
                .get()
                .extracting(Order::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-02: Đơn của khách sắp xếp mới nhất trước")
    void findByCustomerIdOrderByCreatedAtDesc_NewestFirst() {
        Customer customer = persistCustomer("order-customer@speed.vn");
        Order older = persistOrder(customer, "ORD-002", BASE_TIME);
        Order newer = persistOrder(customer, "ORD-003", BASE_TIME.plusHours(1));

        Page<Order> page = orderRepository.findByCustomerIdOrderByCreatedAtDesc(
                customer.getId(), PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Order::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-03: Đơn của tài xế sắp xếp mới nhất trước")
    void findByDriverIdOrderByCreatedAtDesc_NewestFirst() {
        Customer customer = persistCustomer("order-driver@speed.vn");
        Driver driver = persistDriver("order-driver-user@speed.vn");
        Order older = persistOrder(customer, "ORD-004", BASE_TIME);
        older.setDriver(driver);
        orderRepository.saveAndFlush(older);
        Order newer = persistOrder(customer, "ORD-005", BASE_TIME.plusHours(1));
        newer.setDriver(driver);
        orderRepository.saveAndFlush(newer);

        Page<Order> page = orderRepository.findByDriverIdOrderByCreatedAtDesc(
                driver.getId(), PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Order::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-04: Lọc đơn theo trạng thái có phân trang")
    void findByStatus_Paged() {
        Customer customer = persistCustomer("order-status@speed.vn");
        persistOrderWithStatus(customer, "ORD-006", OrderStatus.PENDING, null);
        persistOrderWithStatus(customer, "ORD-007", OrderStatus.PENDING, null);
        persistOrderWithStatus(customer, "ORD-008", OrderStatus.DELIVERED, null);

        Page<Order> page = orderRepository.findByStatus(OrderStatus.PENDING, PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(Order::getStatus)
                .containsOnly(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-05: Lọc đơn theo trạng thái trả danh sách")
    void findByStatus_List() {
        Customer customer = persistCustomer("order-status-list@speed.vn");
        persistOrderWithStatus(customer, "ORD-009", OrderStatus.PENDING, null);
        persistOrderWithStatus(customer, "ORD-010", OrderStatus.DELIVERED, null);

        List<Order> orders = orderRepository.findByStatus(OrderStatus.PENDING);

        assertThat(orders).hasSize(1);
        assertThat(orders.get(0).getOrderCode()).isEqualTo("ORD-009");
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-06: Đếm đơn theo trạng thái")
    void countByStatus_Counts() {
        Customer customer = persistCustomer("order-count@speed.vn");
        persistOrderWithStatus(customer, "ORD-011", OrderStatus.DELIVERED, null);
        persistOrderWithStatus(customer, "ORD-012", OrderStatus.DELIVERED, null);
        persistOrderWithStatus(customer, "ORD-013", OrderStatus.PENDING, null);

        assertThat(orderRepository.countByStatus(OrderStatus.DELIVERED)).isEqualTo(2);
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-07: countOrdersAfter tính cả đơn tại đúng mốc thời gian")
    void countOrdersAfter_IncludesBoundary() {
        Customer customer = persistCustomer("order-count-after@speed.vn");
        persistOrder(customer, "ORD-014", BASE_TIME);
        persistOrder(customer, "ORD-015", BASE_TIME.minusSeconds(1));

        assertThat(orderRepository.countOrdersAfter(BASE_TIME)).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-REPO-ORD-HP-08: calculateRevenueAfter chỉ cộng đơn DELIVERED sau mốc")
    void calculateRevenueAfter_SumsDeliveredAfter() {
        Customer customer = persistCustomer("order-revenue@speed.vn");
        persistOrderWithStatusAndPrice(customer, "ORD-016", OrderStatus.DELIVERED,
                new BigDecimal("25000"), BASE_TIME.plusHours(1));
        persistOrderWithStatusAndPrice(customer, "ORD-017", OrderStatus.DELIVERED,
                new BigDecimal("50000"), BASE_TIME.minusHours(1));
        persistOrderWithStatusAndPrice(customer, "ORD-018", OrderStatus.CANCELLED,
                new BigDecimal("100000"), BASE_TIME.plusHours(1));

        BigDecimal revenue = orderRepository.calculateRevenueAfter(BASE_TIME);

        assertThat(revenue).isEqualByComparingTo("25000");
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-01: Mã đơn không tồn tại trả Optional rỗng")
    void findByOrderCode_Unknown() {
        assertThat(orderRepository.findByOrderCode("ORD-MISSING")).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-02: Khách không có đơn trả Page rỗng")
    void findByCustomerIdOrderByCreatedAtDesc_Unknown() {
        assertThat(orderRepository.findByCustomerIdOrderByCreatedAtDesc(999L, PageRequest.of(0, 10)))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-03: Tài xế không có đơn trả Page rỗng")
    void findByDriverIdOrderByCreatedAtDesc_Unknown() {
        assertThat(orderRepository.findByDriverIdOrderByCreatedAtDesc(999L, PageRequest.of(0, 10)))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-04: Không có đơn ở trạng thái lọc trả Page rỗng")
    void findByStatus_NoMatch() {
        Customer customer = persistCustomer("order-status-empty@speed.vn");
        persistOrderWithStatus(customer, "ORD-019", OrderStatus.PENDING, null);

        assertThat(orderRepository.findByStatus(OrderStatus.CANCELLED, PageRequest.of(0, 10)))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-05: countByStatus không có đơn trả 0")
    void countByStatus_NoRows() {
        assertThat(orderRepository.countByStatus(OrderStatus.CANCELLED)).isZero();
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-06: countOrdersAfter mốc tương lai trả 0")
    void countOrdersAfter_NoRows() {
        Customer customer = persistCustomer("order-count-empty@speed.vn");
        persistOrder(customer, "ORD-020", BASE_TIME);

        assertThat(orderRepository.countOrdersAfter(BASE_TIME.plusDays(1))).isZero();
    }

    @Test
    @DisplayName("TC-REPO-ORD-ED-07: calculateRevenueAfter không có đơn sau mốc trả ZERO")
    void calculateRevenueAfter_NoRows() {
        Customer customer = persistCustomer("order-revenue-empty@speed.vn");
        persistOrderWithStatusAndPrice(customer, "ORD-021", OrderStatus.DELIVERED,
                new BigDecimal("25000"), BASE_TIME.minusHours(1));

        BigDecimal revenue = orderRepository.calculateRevenueAfter(BASE_TIME);

        assertThat(revenue).isNotNull();
        assertThat(revenue.compareTo(BigDecimal.ZERO)).isZero();
    }

    @Test
    @DisplayName("TC-REPO-ORD-EX-01: Mã đơn trùng vi phạm unique constraint")
    void duplicateOrderCode_Throws() {
        Customer customer = persistCustomer("order-duplicate@speed.vn");
        persistOrder(customer, "ORD-DUP", null);

        assertThatThrownBy(() -> orderRepository.saveAndFlush(EntityFixtures.order(customer, "ORD-DUP")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Customer persistCustomer(String email) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        return entityManager.persistAndFlush(EntityFixtures.customer(user));
    }

    private Driver persistDriver(String email) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        return entityManager.persistAndFlush(EntityFixtures.driver(user));
    }

    private Order persistOrder(Customer customer, String orderCode, LocalDateTime createdAt) {
        Order order = orderRepository.saveAndFlush(EntityFixtures.order(customer, orderCode));
        if (createdAt != null) {
            updateCreatedAt(order.getId(), createdAt);
        }
        return order;
    }

    private Order persistOrderWithStatus(Customer customer, String orderCode,
                                         OrderStatus status, LocalDateTime createdAt) {
        Order order = EntityFixtures.order(customer, orderCode);
        order.setStatus(status);
        order = orderRepository.saveAndFlush(order);
        if (createdAt != null) {
            updateCreatedAt(order.getId(), createdAt);
        }
        return order;
    }

    private Order persistOrderWithStatusAndPrice(Customer customer, String orderCode,
                                                 OrderStatus status, BigDecimal totalPrice,
                                                 LocalDateTime createdAt) {
        Order order = EntityFixtures.order(customer, orderCode);
        order.setStatus(status);
        order.setTotalPrice(totalPrice);
        order = orderRepository.saveAndFlush(order);
        updateCreatedAt(order.getId(), createdAt);
        return order;
    }

    private void updateCreatedAt(Long orderId, LocalDateTime createdAt) {
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(createdAt), orderId);
        entityManager.clear();
    }
}
