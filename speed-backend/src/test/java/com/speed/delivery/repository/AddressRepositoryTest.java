package com.speed.delivery.repository;

import com.speed.delivery.entity.Address;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.User;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("AddressRepository JPA Tests")
class AddressRepositoryTest {

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("TC-REPO-ADR-HP-01: Địa chỉ mặc định đứng trước trong danh sách")
    void findByCustomerIdOrderByIsDefaultDesc_DefaultFirst() {
        Customer customer = persistCustomer("address@speed.vn");
        Address normal = addressRepository.saveAndFlush(EntityFixtures.address(customer, false));
        Address defaultAddress = addressRepository.saveAndFlush(EntityFixtures.address(customer, true));

        List<Address> addresses = addressRepository.findByCustomerIdOrderByIsDefaultDesc(customer.getId());

        assertThat(addresses).hasSize(2);
        assertThat(addresses.get(0).getId()).isEqualTo(defaultAddress.getId());
        assertThat(addresses.get(0).getIsDefault()).isTrue();
        assertThat(addresses.get(1).getId()).isEqualTo(normal.getId());
    }

    @Test
    @DisplayName("TC-REPO-ADR-ED-01: Customer không có địa chỉ trả danh sách rỗng")
    void findByCustomerIdOrderByIsDefaultDesc_Unknown() {
        assertThat(addressRepository.findByCustomerIdOrderByIsDefaultDesc(999L)).isEmpty();
    }

    private Customer persistCustomer(String email) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        return entityManager.persistAndFlush(EntityFixtures.customer(user));
    }
}
