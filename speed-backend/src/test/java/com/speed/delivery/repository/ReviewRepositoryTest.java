package com.speed.delivery.repository;

import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Review;
import com.speed.delivery.entity.User;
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

import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("ReviewRepository JPA Tests")
class ReviewRepositoryTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-REV-HP-01: Tìm đánh giá theo order id trả đúng bản ghi")
    void findByOrderId_Found() {
        Review saved = persistReview("review@speed.vn", "ORD-REV-01", 5, BASE_TIME);

        assertThat(reviewRepository.findByOrderId(saved.getOrder().getId()))
                .isPresent()
                .get()
                .extracting(Review::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-REV-HP-02: Đánh giá của tài xế sắp xếp mới nhất trước")
    void findByDriverIdOrderByCreatedAtDesc_NewestFirst() {
        Customer customer = persistCustomer("review-driver@speed.vn");
        Driver driver = persistDriver("review-driver-user@speed.vn");
        Review older = persistReview(customer, driver, "ORD-REV-02", 4, BASE_TIME);
        Review newer = persistReview(customer, driver, "ORD-REV-03", 5, BASE_TIME.plusHours(1));

        Page<Review> page = reviewRepository.findByDriverIdOrderByCreatedAtDesc(
                driver.getId(), PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Review::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-REV-HP-03: existsByOrderId trả true khi đơn đã được đánh giá")
    void existsByOrderId_True() {
        Review saved = persistReview("review-exists@speed.vn", "ORD-REV-04", 5, BASE_TIME);

        assertThat(reviewRepository.existsByOrderId(saved.getOrder().getId())).isTrue();
    }

    @Test
    @DisplayName("TC-REPO-REV-HP-04: Điểm trung bình của tài xế được tính đúng")
    void calculateAverageRatingByDriverId_Average() {
        Customer customer = persistCustomer("review-average@speed.vn");
        Driver driver = persistDriver("review-average-user@speed.vn");
        persistReview(customer, driver, "ORD-REV-05", 4, BASE_TIME);
        persistReview(customer, driver, "ORD-REV-06", 5, BASE_TIME.plusHours(1));

        Double average = reviewRepository.calculateAverageRatingByDriverId(driver.getId());

        assertThat(average).isEqualTo(4.5);
    }

    @Test
    @DisplayName("TC-REPO-REV-ED-01: Order id không tồn tại trả Optional rỗng")
    void findByOrderId_Unknown() {
        assertThat(reviewRepository.findByOrderId(999L)).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-REV-ED-02: Tài xế không có đánh giá trả Page rỗng")
    void findByDriverIdOrderByCreatedAtDesc_Unknown() {
        assertThat(reviewRepository.findByDriverIdOrderByCreatedAtDesc(999L, PageRequest.of(0, 10)))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-REV-ED-03: existsByOrderId trả false khi đơn chưa được đánh giá")
    void existsByOrderId_False() {
        assertThat(reviewRepository.existsByOrderId(999L)).isFalse();
    }

    @Test
    @DisplayName("TC-REPO-REV-ED-04: Tài xế không có review trả điểm trung bình null")
    void calculateAverageRatingByDriverId_NoReviews() {
        Driver driver = persistDriver("review-empty-user@speed.vn");

        assertThat(reviewRepository.calculateAverageRatingByDriverId(driver.getId())).isNull();
    }

    @Test
    @DisplayName("TC-REPO-REV-EX-01: Hai đánh giá cùng order vi phạm unique constraint")
    void duplicateOrder_Throws() {
        Customer customer = persistCustomer("review-duplicate@speed.vn");
        Driver driver = persistDriver("review-duplicate-user@speed.vn");
        Review saved = persistReview(customer, driver, "ORD-REV-07", 5, BASE_TIME);

        assertThatThrownBy(() -> reviewRepository.saveAndFlush(
                EntityFixtures.review(saved.getOrder(), customer, driver, 4)))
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

    private Review persistReview(String email, String orderCode, int rating, LocalDateTime createdAt) {
        Customer customer = persistCustomer(email);
        Driver driver = persistDriver(email.replace("@", "-driver@"));
        return persistReview(customer, driver, orderCode, rating, createdAt);
    }

    private Review persistReview(Customer customer, Driver driver, String orderCode,
                                 int rating, LocalDateTime createdAt) {
        Order order = entityManager.persistAndFlush(EntityFixtures.order(customer, orderCode));
        Review review = reviewRepository.saveAndFlush(
                EntityFixtures.review(order, customer, driver, rating));
        jdbcTemplate.update("UPDATE reviews SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(createdAt), review.getId());
        entityManager.clear();
        return review;
    }
}
