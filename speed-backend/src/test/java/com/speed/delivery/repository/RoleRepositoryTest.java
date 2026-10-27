package com.speed.delivery.repository;

import com.speed.delivery.entity.Role;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("RoleRepository JPA Tests")
class RoleRepositoryTest {

    @Autowired
    private RoleRepository roleRepository;

    @Test
    @DisplayName("TC-REPO-ROLE-HP-01: Tìm vai trò theo tên trả đúng bản ghi")
    void findByName_Found() {
        Role saved = roleRepository.saveAndFlush(EntityFixtures.role("ROLE_ADMIN"));

        assertThat(roleRepository.findByName("ROLE_ADMIN"))
                .isPresent()
                .get()
                .extracting(Role::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-ROLE-ED-01: Tên vai trò không tồn tại trả Optional rỗng")
    void findByName_Unknown() {
        assertThat(roleRepository.findByName("ROLE_MISSING")).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-ROLE-EX-01: Tên vai trò trùng vi phạm unique constraint")
    void duplicateName_Throws() {
        roleRepository.saveAndFlush(EntityFixtures.role("ROLE_ADMIN"));

        assertThatThrownBy(() -> roleRepository.saveAndFlush(EntityFixtures.role("ROLE_ADMIN")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
