package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.response.OrderResponse;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.DriverStatus;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.DriverRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.DriverServiceImpl;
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
 * Phương án B (No-Mock) - DriverServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code DriverServiceImplTest} (Phương án A - Mock).
 *
 * <p>Chuỗi cộng tác thật: DriverService → OrderService.assignDriver / updateOrderStatus
 * → NotificationService + AuditLogService, không mock lớp nào.</p>
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] DriverServiceImpl - Repository thật + H2")
class DriverNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private DriverServiceImpl driverService;
    @Autowired private DriverRepository driverRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private OrderRepository orderRepository;

    private Driver driver;

    @BeforeEach
    void seed() {
        User user = EntityFixtures.user("drv-" + System.nanoTime() + "@speed.vn", "0901111111");
        user.setFullName("Tran Van Tai Xe");
        user.setAvatarUrl("https://speed.vn/avatars/driver1.jpg");
        user = userRepository.save(user);

        driver = EntityFixtures.driver(user);
        driver.setLicensePlate("59A-12345");
        driver.setVehicleType("MOTORBIKE");
        driver.setRating(new BigDecimal("4.5"));
        driver.setTotalDeliveries(10);
        driver.setTotalEarnings(new BigDecimal("800000"));
        driver = driverRepository.save(driver);
    }

    private Order newPendingOrder() {
        User customerUser = EntityFixtures.user(
                "drv-cust-" + System.nanoTime() + "@speed.vn", "0902222222");
        customerUser = userRepository.save(customerUser);
        Customer customer = customerRepository.save(EntityFixtures.customer(customerUser));
        return orderRepository.save(EntityFixtures.order(customer, "SPD" + System.nanoTime()));
    }

    @Test
    @DisplayName("DR-01: Bật trạng thái khả dụng - ONLINE, isAvailable = true")
    void dr01_toggleAvailability_setOnline() {
        driverService.toggleAvailability(driver.getId(), true);

        Driver reloaded = driverRepository.findById(driver.getId()).orElseThrow();
        assertThat(reloaded.getIsAvailable()).isTrue();
        assertThat(reloaded.getStatus()).isEqualTo(DriverStatus.ONLINE);
    }

    @Test
    @DisplayName("DR-02: Nhận đơn thành công - ASSIGNED, tài xế chuyển BUSY")
    void dr02_acceptOrder_success() {
        driver.setIsAvailable(true);
        driver.setStatus(DriverStatus.ONLINE);
        driverRepository.save(driver);
        Order order = newPendingOrder();

        OrderResponse response = driverService.acceptOrder(driver.getId(), order.getId());

        assertThat(response.getStatus()).isEqualTo("ASSIGNED");
        assertThat(response.getDriverId()).isEqualTo(driver.getId());
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.ASSIGNED);

        Driver reloadedDriver = driverRepository.findById(driver.getId()).orElseThrow();
        assertThat(reloadedDriver.getIsAvailable()).isFalse();
        assertThat(reloadedDriver.getStatus()).isEqualTo(DriverStatus.BUSY);
    }

    @Test
    @DisplayName("DR-03: Nhận đơn - tài xế không khả dụng → BadRequestException, đơn giữ PENDING")
    void dr03_acceptOrder_driverUnavailable() {
        Order order = newPendingOrder();

        assertThatThrownBy(() -> driverService.acceptOrder(driver.getId(), order.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không khả dụng");

        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("DR-04: Lấy thu nhập tài xế - trả đúng tổng thu nhập")
    void dr04_getEarnings_success() {
        assertThat(driverService.getEarnings(driver.getId())).isEqualByComparingTo("800000");
    }

    @Test
    @DisplayName("DR-05: Hoàn thành giao hàng - đơn chưa IN_TRANSIT → BadRequestException")
    void dr05_completeDelivery_wrongStatus() {
        Order order = newPendingOrder();
        order.setDriver(driver);
        order.setStatus(OrderStatus.PENDING);
        orderRepository.save(order);

        assertThatThrownBy(() -> driverService.completeDelivery(driver.getId(), order.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("chưa đang giao");

        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING);
    }
}
