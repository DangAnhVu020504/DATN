package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.response.DashboardResponse;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.DriverRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.AdminServiceImpl;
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
 * Phương án B (No-Mock) - AdminServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code AdminServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] AdminServiceImpl - Repository thật + H2")
class AdminNoMockExperimentTest extends AbstractNoMockExperiment {

    private static final long MISSING_ID = 9_999_999L;

    @Autowired private AdminServiceImpl adminService;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private DriverRepository driverRepository;
    @Autowired private OrderRepository orderRepository;

    private User adminUser;

    @BeforeEach
    void seed() {
        adminUser = userRepository.save(
                EntityFixtures.user("admin-" + System.nanoTime() + "@speed.vn", "0901010101"));
    }

    private String uniquePhone() {
        return "09" + String.format("%08d", Math.floorMod(System.nanoTime(), 100_000_000L));
    }

    private void seedOrder(OrderStatus status, String totalPrice) {
        User customerUser = EntityFixtures.user(
                "ad-cust-" + System.nanoTime() + "@speed.vn", uniquePhone());
        customerUser = userRepository.save(customerUser);
        Customer customer = customerRepository.save(EntityFixtures.customer(customerUser));
        Order order = EntityFixtures.order(customer, "SPD" + System.nanoTime());
        order.setStatus(status);
        order.setTotalPrice(new BigDecimal(totalPrice));
        orderRepository.save(order);
    }

    @Test
    @DisplayName("AD-01: Dashboard stats - đếm đơn, khách, tài xế và doanh thu thật")
    void ad01_getDashboardStats_success() {
        User driverUser = EntityFixtures.user(
                "ad-drv-" + System.nanoTime() + "@speed.vn", "0903030303");
        driverUser = userRepository.save(driverUser);
        driverRepository.save(EntityFixtures.driver(driverUser));
        seedOrder(OrderStatus.PENDING, "0");
        seedOrder(OrderStatus.DELIVERED, "100000");

        DashboardResponse response = adminService.getDashboardStats();

        assertThat(response.getTotalOrders()).isEqualTo(2);
        assertThat(response.getTotalCustomers()).isEqualTo(2);
        assertThat(response.getTotalDrivers()).isEqualTo(1);
        assertThat(response.getTotalRevenue()).isEqualByComparingTo("100000");
        assertThat(response.getPendingOrders()).isEqualTo(1);
        assertThat(response.getCompletedOrders()).isEqualTo(1);
        assertThat(response.getCancelledOrders()).isZero();
    }

    @Test
    @DisplayName("AD-02: Dashboard stats - chưa có đơn delivered → doanh thu 0")
    void ad02_getDashboardStats_nullRevenue() {
        DashboardResponse response = adminService.getDashboardStats();

        assertThat(response.getTotalOrders()).isZero();
        assertThat(response.getTotalRevenue()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("AD-03: Toggle user không tồn tại → ResourceNotFoundException, không ghi audit log")
    void ad03_toggleUserActive_notFound() {
        assertThatThrownBy(() -> adminService.toggleUserActive(MISSING_ID, true))
                .isInstanceOf(ResourceNotFoundException.class);

        assertThat(userRepository.findById(adminUser.getId()).orElseThrow().getIsActive()).isTrue();
    }
}
