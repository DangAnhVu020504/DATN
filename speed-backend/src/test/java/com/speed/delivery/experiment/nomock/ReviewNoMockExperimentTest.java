package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.response.ReviewResponse;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.DriverRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.ReviewRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.ReviewServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - ReviewServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code ReviewServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] ReviewServiceImpl - Repository thật + H2")
class ReviewNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private ReviewServiceImpl reviewService;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private DriverRepository driverRepository;
    @Autowired private UserRepository userRepository;

    private Customer customer;
    private Driver driver;
    private Order order;

    @BeforeEach
    void seed() {
        User custUser = EntityFixtures.user(
                "rv-cust-" + System.nanoTime() + "@speed.vn", "0906666666");
        custUser.setFullName("Khách");
        custUser = userRepository.save(custUser);
        customer = customerRepository.save(EntityFixtures.customer(custUser));

        User drvUser = EntityFixtures.user(
                "rv-drv-" + System.nanoTime() + "@speed.vn", "0907777777");
        drvUser.setFullName("Tài xế");
        drvUser = userRepository.save(drvUser);
        driver = driverRepository.save(EntityFixtures.driver(drvUser));

        order = EntityFixtures.order(customer, "SPD" + System.nanoTime());
        order.setDriver(driver);
        order.setStatus(OrderStatus.DELIVERED);
        order = orderRepository.save(order);
    }

    @Test
    @DisplayName("RE-01: Đánh giá 5 sao thành công - cập nhật rating tài xế")
    void re01_createReview_success() {
        ReviewResponse response = reviewService.createReview(
                customer.getId(), order.getId(), 5, "Tuyệt vời");

        assertThat(response.getRating()).isEqualTo(5);
        assertThat(response.getComment()).isEqualTo("Tuyệt vời");
        assertThat(reviewRepository.existsByOrderId(order.getId())).isTrue();
        assertThat(driverRepository.findById(driver.getId()).orElseThrow().getRating())
                .isEqualByComparingTo("5.00");
    }

    @Test
    @DisplayName("RE-02: Rating ngoài khoảng 1-5 → BadRequestException")
    void re02_createReview_invalidRating() {
        assertThatThrownBy(() -> reviewService.createReview(customer.getId(), order.getId(), 0, ""))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("1 đến 5");

        assertThatThrownBy(() -> reviewService.createReview(customer.getId(), order.getId(), 6, ""))
                .isInstanceOf(BadRequestException.class);

        assertThat(reviewRepository.count()).isZero();
    }

    @Test
    @DisplayName("RE-03: Đánh giá trùng - đơn đã được đánh giá → BadRequestException")
    void re03_createReview_alreadyReviewed() {
        reviewRepository.save(EntityFixtures.review(order, customer, driver, 4));

        assertThatThrownBy(() -> reviewService.createReview(customer.getId(), order.getId(), 5, "ok"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("đã được đánh giá");

        assertThat(reviewRepository.count()).isEqualTo(1);
    }
}
