package com.speed.delivery.repository;

import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.DriverStatus;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("DriverRepository JPA Tests")
class DriverRepositoryTest {

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("TC-REPO-DRV-HP-01: Tìm tài xế theo user id trả đúng bản ghi")
    void findByUserId_Found() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("driver@speed.vn"));
        Driver saved = driverRepository.saveAndFlush(EntityFixtures.driver(user));

        assertThat(driverRepository.findByUserId(user.getId()))
                .isPresent()
                .get()
                .extracting(Driver::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-DRV-HP-02: Lọc tài xế available đúng trạng thái")
    void findByIsAvailableTrueAndStatus_Filters() {
        persistDriver("online-available@speed.vn", "0901234567", true, DriverStatus.ONLINE);
        persistDriver("online-unavailable@speed.vn", "0901234568", false, DriverStatus.ONLINE);
        persistDriver("offline-available@speed.vn", "0901234569", true, DriverStatus.OFFLINE);

        List<Driver> drivers = driverRepository.findByIsAvailableTrueAndStatus(DriverStatus.ONLINE);

        assertThat(drivers)
                .hasSize(1)
                .allSatisfy(driver -> {
                    assertThat(driver.getIsAvailable()).isTrue();
                    assertThat(driver.getStatus()).isEqualTo(DriverStatus.ONLINE);
                });
    }

    @Test
    @DisplayName("TC-REPO-DRV-HP-03: Top 10 tài xế sắp xếp giảm dần theo số đơn")
    void findTop10ByOrderByTotalDeliveriesDesc_LimitsAndOrders() {
        for (int i = 1; i <= 12; i++) {
            Driver driver = EntityFixtures.driver(persistUser("top-" + i + "@speed.vn", "09010000" + i));
            driver.setTotalDeliveries(i);
            driverRepository.saveAndFlush(driver);
        }

        List<Driver> drivers = driverRepository.findTop10ByOrderByTotalDeliveriesDesc();

        assertThat(drivers).hasSize(10);
        assertThat(drivers.get(0).getTotalDeliveries()).isEqualTo(12);
        assertThat(drivers.get(9).getTotalDeliveries()).isEqualTo(3);
    }

    @Test
    @DisplayName("TC-REPO-DRV-ED-01: User id không tồn tại trả Optional rỗng")
    void findByUserId_Unknown() {
        assertThat(driverRepository.findByUserId(999L)).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-DRV-ED-02: Không có tài xế khớp available và trạng thái trả danh sách rỗng")
    void findByIsAvailableTrueAndStatus_NoMatch() {
        persistDriver("busy@speed.vn", "0901234567", false, DriverStatus.BUSY);

        assertThat(driverRepository.findByIsAvailableTrueAndStatus(DriverStatus.ONLINE)).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-DRV-ED-03: Ít hơn 10 bản ghi thì trả tất cả đúng thứ tự")
    void findTop10ByOrderByTotalDeliveriesDesc_FewerThanTen() {
        Driver first = EntityFixtures.driver(persistUser("few-1@speed.vn", "0901234567"));
        first.setTotalDeliveries(5);
        driverRepository.saveAndFlush(first);
        Driver second = EntityFixtures.driver(persistUser("few-2@speed.vn", "0912345678"));
        second.setTotalDeliveries(9);
        driverRepository.saveAndFlush(second);

        List<Driver> drivers = driverRepository.findTop10ByOrderByTotalDeliveriesDesc();

        assertThat(drivers).hasSize(2);
        assertThat(drivers).extracting(Driver::getTotalDeliveries).containsExactly(9, 5);
    }

    @Test
    @DisplayName("TC-REPO-DRV-EX-01: Hai tài xế cùng user vi phạm unique constraint")
    void duplicateUser_Throws() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("duplicate-driver@speed.vn"));
        driverRepository.saveAndFlush(EntityFixtures.driver(user));

        assertThatThrownBy(() -> driverRepository.saveAndFlush(EntityFixtures.driver(user)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private User persistUser(String email, String phone) {
        return entityManager.persistAndFlush(EntityFixtures.user(email, phone));
    }

    private Driver persistDriver(String email, String phone, boolean available, DriverStatus status) {
        Driver driver = EntityFixtures.driver(persistUser(email, phone));
        driver.setIsAvailable(available);
        driver.setStatus(status);
        return driverRepository.saveAndFlush(driver);
    }
}
