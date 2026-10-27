package com.speed.delivery.repository;

import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.User;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("CustomerRepository JPA Tests")
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("TC-REPO-CUS-HP-01: Tìm khách hàng theo user id trả đúng bản ghi")
    void findByUserId_Found() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("customer@speed.vn"));
        Customer saved = customerRepository.saveAndFlush(EntityFixtures.customer(user));

        assertThat(customerRepository.findByUserId(user.getId()))
                .isPresent()
                .get()
                .extracting(Customer::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-CUS-ED-01: User id không tồn tại trả Optional rỗng")
    void findByUserId_Unknown() {
        assertThat(customerRepository.findByUserId(999L)).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-CUS-EX-01: Hai khách hàng cùng user vi phạm unique constraint")
    void duplicateUser_Throws() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("duplicate-customer@speed.vn"));
        customerRepository.saveAndFlush(EntityFixtures.customer(user));

        assertThatThrownBy(() -> customerRepository.saveAndFlush(EntityFixtures.customer(user)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
