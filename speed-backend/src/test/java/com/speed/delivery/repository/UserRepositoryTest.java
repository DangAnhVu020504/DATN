package com.speed.delivery.repository;

import com.speed.delivery.entity.User;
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
@DisplayName("UserRepository JPA Tests")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("TC-REPO-USER-HP-01: Tìm người dùng theo email trả đúng bản ghi")
    void findByEmail_Found() {
        User saved = userRepository.saveAndFlush(EntityFixtures.user("user@speed.vn", "0901234567"));

        assertThat(userRepository.findByEmail("user@speed.vn"))
                .isPresent()
                .get()
                .extracting(User::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-USER-HP-02: Tìm người dùng theo số điện thoại trả đúng bản ghi")
    void findByPhone_Found() {
        User saved = userRepository.saveAndFlush(EntityFixtures.user("phone@speed.vn", "0901234567"));

        assertThat(userRepository.findByPhone("0901234567"))
                .isPresent()
                .get()
                .extracting(User::getEmail)
                .isEqualTo(saved.getEmail());
    }

    @Test
    @DisplayName("TC-REPO-USER-HP-03: existsByEmail trả true khi email tồn tại")
    void existsByEmail_True() {
        userRepository.saveAndFlush(EntityFixtures.user("exists@speed.vn", "0901234567"));

        assertThat(userRepository.existsByEmail("exists@speed.vn")).isTrue();
    }

    @Test
    @DisplayName("TC-REPO-USER-HP-04: existsByPhone trả true khi số điện thoại tồn tại")
    void existsByPhone_True() {
        userRepository.saveAndFlush(EntityFixtures.user("exists-phone@speed.vn", "0901234567"));

        assertThat(userRepository.existsByPhone("0901234567")).isTrue();
    }

    @Test
    @DisplayName("TC-REPO-USER-ED-01: Email không tồn tại trả Optional rỗng")
    void findByEmail_Unknown() {
        assertThat(userRepository.findByEmail("missing@speed.vn")).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-USER-ED-02: Số điện thoại không tồn tại trả Optional rỗng")
    void findByPhone_Unknown() {
        assertThat(userRepository.findByPhone("0999999999")).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-USER-ED-03: existsByEmail trả false khi email không tồn tại")
    void existsByEmail_False() {
        assertThat(userRepository.existsByEmail("missing@speed.vn")).isFalse();
    }

    @Test
    @DisplayName("TC-REPO-USER-ED-04: existsByPhone trả false khi số điện thoại không tồn tại")
    void existsByPhone_False() {
        assertThat(userRepository.existsByPhone("0999999999")).isFalse();
    }

    @Test
    @DisplayName("TC-REPO-USER-EX-01: Email trùng vi phạm unique constraint")
    void duplicateEmail_Throws() {
        userRepository.saveAndFlush(EntityFixtures.user("duplicate@speed.vn", "0901234567"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(
                EntityFixtures.user("duplicate@speed.vn", "0912345678")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("TC-REPO-USER-EX-02: Số điện thoại trùng vi phạm unique constraint")
    void duplicatePhone_Throws() {
        userRepository.saveAndFlush(EntityFixtures.user("first@speed.vn", "0901234567"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(
                EntityFixtures.user("second@speed.vn", "0901234567")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
