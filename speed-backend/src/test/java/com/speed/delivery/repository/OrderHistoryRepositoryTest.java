package com.speed.delivery.repository;

import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.OrderHistory;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("OrderHistoryRepository JPA Tests")
class OrderHistoryRepositoryTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private OrderHistoryRepository orderHistoryRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-ORH-HP-01: Lịch sử đơn hàng sắp xếp mới nhất trước")
    void findByOrderIdOrderByCreatedAtDesc_NewestFirst() {
        Customer customer = persistCustomer("history@speed.vn");
        Order order = entityManager.persistAndFlush(EntityFixtures.order(customer, "ORD-HIS-01"));
        OrderHistory older = orderHistoryRepository.saveAndFlush(
                EntityFixtures.orderHistory(order, OrderStatus.PENDING));
        OrderHistory newer = orderHistoryRepository.saveAndFlush(
                EntityFixtures.orderHistory(order, OrderStatus.CONFIRMED));
        jdbcTemplate.update("UPDATE order_history SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(BASE_TIME), older.getId());
        jdbcTemplate.update("UPDATE order_history SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(BASE_TIME.plusHours(1)), newer.getId());
        entityManager.clear();

        List<OrderHistory> histories = orderHistoryRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());

        assertThat(histories)
                .extracting(OrderHistory::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-ORH-ED-01: Đơn hàng không có lịch sử trả danh sách rỗng")
    void findByOrderIdOrderByCreatedAtDesc_Unknown() {
        assertThat(orderHistoryRepository.findByOrderIdOrderByCreatedAtDesc(999L)).isEmpty();
    }

    private Customer persistCustomer(String email) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        return entityManager.persistAndFlush(EntityFixtures.customer(user));
    }
}
