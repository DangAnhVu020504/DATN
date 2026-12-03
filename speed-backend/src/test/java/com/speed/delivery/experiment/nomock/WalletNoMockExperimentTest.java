package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.response.WalletResponse;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.Transaction;
import com.speed.delivery.entity.User;
import com.speed.delivery.entity.Wallet;
import com.speed.delivery.enums.TransactionType;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.repository.CustomerRepository;
import com.speed.delivery.repository.DriverRepository;
import com.speed.delivery.repository.OrderRepository;
import com.speed.delivery.repository.TransactionRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.repository.WalletRepository;
import com.speed.delivery.service.impl.WalletServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - WalletServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code WalletServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] WalletServiceImpl - Repository thật + H2")
class WalletNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private WalletServiceImpl walletService;
    @Autowired private WalletRepository walletRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private DriverRepository driverRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private OrderRepository orderRepository;

    private Driver driver;
    private Order order;

    @BeforeEach
    void seed() {
        User driverUser = EntityFixtures.user(
                "wl-drv-" + System.nanoTime() + "@speed.vn", "0908888888");
        driverUser.setFullName("Tran Van Tai Xe");
        driverUser = userRepository.save(driverUser);
        driver = driverRepository.save(EntityFixtures.driver(driverUser));

        User customerUser = EntityFixtures.user(
                "wl-cust-" + System.nanoTime() + "@speed.vn", "0909999999");
        customerUser = userRepository.save(customerUser);
        Customer customer = customerRepository.save(EntityFixtures.customer(customerUser));
        order = orderRepository.save(EntityFixtures.order(customer, "SPD" + System.nanoTime()));
    }

    private Wallet walletWith(String balance) {
        Wallet wallet = EntityFixtures.wallet(driver);
        wallet.setBalance(new BigDecimal(balance));
        return walletRepository.save(wallet);
    }

    @Test
    @DisplayName("WA-01: Lấy ví thành công - ví đã tồn tại, không tạo ví mới")
    void wa01_getWallet_success() {
        Wallet wallet = walletWith("500000");

        WalletResponse result = walletService.getWallet(driver.getId());

        assertThat(result.getId()).isEqualTo(wallet.getId());
        assertThat(result.getDriverId()).isEqualTo(driver.getId());
        assertThat(result.getDriverName()).isEqualTo("Tran Van Tai Xe");
        assertThat(result.getBalance()).isEqualByComparingTo("500000");
        assertThat(walletRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("WA-02: Cộng thu nhập thành công - số dư tăng, ghi Transaction EARNING")
    void wa02_addEarning_success() {
        walletWith("500000");

        WalletResponse result = walletService.addEarning(
                driver.getId(), order.getId(), new BigDecimal("32000"));

        assertThat(result.getBalance()).isEqualByComparingTo("532000");

        List<Transaction> transactions = transactionRepository.findAll();
        assertThat(transactions).hasSize(1);
        Transaction transaction = transactions.get(0);
        assertThat(transaction.getType()).isEqualTo(TransactionType.EARNING);
        assertThat(transaction.getAmount()).isEqualByComparingTo("32000");
        assertThat(transaction.getBalanceAfter()).isEqualByComparingTo("532000");
        assertThat(transaction.getOrder().getId()).isEqualTo(order.getId());
        assertThat(transaction.getDescription()).contains("#" + order.getId());
    }

    @Test
    @DisplayName("WA-03: Số dư không đủ → BadRequestException, số dư giữ nguyên")
    void wa03_withdraw_insufficientBalance() {
        walletWith("500000");

        assertThatThrownBy(() -> walletService.withdraw(driver.getId(), new BigDecimal("600000")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Số dư không đủ");

        assertThat(walletRepository.findByDriverId(driver.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("500000");
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    @DisplayName("WA-04: Số tiền rút không dương → BadRequestException, không ghi giao dịch")
    void wa04_withdraw_nonPositiveAmount() {
        walletWith("500000");

        assertThatThrownBy(() -> walletService.withdraw(driver.getId(), new BigDecimal("-50000")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("lớn hơn 0");

        assertThat(walletRepository.findByDriverId(driver.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("500000");
        assertThat(transactionRepository.count()).isZero();
    }
}
