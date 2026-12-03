package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.request.AddressRequest;
import com.speed.delivery.dto.request.UpdateProfileRequest;
import com.speed.delivery.dto.response.AddressResponse;
import com.speed.delivery.dto.response.UserResponse;
import com.speed.delivery.entity.Address;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.User;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.exception.DuplicateResourceException;
import com.speed.delivery.repository.AddressRepository;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.CustomerServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - CustomerServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code CustomerServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] CustomerServiceImpl - Repository thật + H2")
class CustomerNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private CustomerServiceImpl customerService;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private AddressRepository addressRepository;

    private User user;
    private Customer customer;

    @BeforeEach
    void seed() {
        user = EntityFixtures.user("cust-" + System.nanoTime() + "@speed.vn", "0901234567");
        user.setFullName("Nguyen Van Khach");
        user = userRepository.save(user);
        customer = customerRepository.save(EntityFixtures.customer(user));
    }

    private AddressRequest addressRequest(boolean isDefault) {
        return AddressRequest.builder()
                .label("Công ty").contactName("Tran Van B").contactPhone("0909999999")
                .addressLine("456 Le Loi, Q.3").ward("Ward 1").district("Quận 3").city("TP.HCM")
                .latitude(10.7840).longitude(106.6880).isDefault(isDefault).build();
    }

    @Test
    @DisplayName("CU-01: Cập nhật hồ sơ - chỉ đổi fullName, giữ nguyên SĐT")
    void cu01_updateProfile_fullName() {
        UserResponse response = customerService.updateProfile(user.getEmail(),
                UpdateProfileRequest.builder().fullName("Nguyen Van Moi").build());

        assertThat(response.getFullName()).isEqualTo("Nguyen Van Moi");

        User reloaded = userRepository.findByEmail(user.getEmail()).orElseThrow();
        assertThat(reloaded.getFullName()).isEqualTo("Nguyen Van Moi");
        assertThat(reloaded.getPhone()).isEqualTo("0901234567");
    }

    @Test
    @DisplayName("CU-02: Cập nhật hồ sơ - SĐT đã có người dùng → DuplicateResourceException")
    void cu02_updateProfile_duplicatePhone() {
        User other = EntityFixtures.user("other-" + System.nanoTime() + "@speed.vn", "0999888777");
        userRepository.save(other);

        assertThatThrownBy(() -> customerService.updateProfile(user.getEmail(),
                UpdateProfileRequest.builder().phone("0999888777").build()))
                .isInstanceOf(DuplicateResourceException.class);

        assertThat(userRepository.findByEmail(user.getEmail()).orElseThrow().getPhone())
                .isEqualTo("0901234567");
    }

    @Test
    @DisplayName("CU-03: Thêm địa chỉ mặc định - reset địa chỉ mặc định cũ")
    void cu03_addAddress_setDefault_resetsOld() {
        Address oldAddress = addressRepository.save(EntityFixtures.address(customer, true));

        customerService.addAddress(customer.getId(), addressRequest(true));

        List<Address> addresses = addressRepository.findByCustomerIdOrderByIsDefaultDesc(customer.getId());
        assertThat(addresses).hasSize(2);
        assertThat(addresses).filteredOn(Address::getIsDefault).hasSize(1);
        assertThat(addressRepository.findById(oldAddress.getId()).orElseThrow().getIsDefault()).isFalse();
    }

    @Test
    @DisplayName("CU-04: Cập nhật địa chỉ của khách khác → BadRequestException, không lưu")
    void cu04_updateAddress_wrongCustomer() {
        User otherUser = EntityFixtures.user(
                "other-" + System.nanoTime() + "@speed.vn", "0999777666");
        otherUser = userRepository.save(otherUser);
        Customer otherCustomer = customerRepository.save(EntityFixtures.customer(otherUser));
        Address otherAddress = addressRepository.save(EntityFixtures.address(otherCustomer));

        assertThatThrownBy(() -> customerService.updateAddress(
                customer.getId(), otherAddress.getId(), addressRequest(false)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không thuộc");

        Address reloaded = addressRepository.findById(otherAddress.getId()).orElseThrow();
        assertThat(reloaded.getLabel()).isEqualTo("Home");
    }
}
