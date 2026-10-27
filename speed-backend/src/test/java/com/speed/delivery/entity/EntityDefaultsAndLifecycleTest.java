package com.speed.delivery.entity;

import com.speed.delivery.enums.DeliveryType;
import com.speed.delivery.enums.DiscountType;
import com.speed.delivery.enums.DriverStatus;
import com.speed.delivery.enums.NotificationType;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.enums.PaymentMethod;
import com.speed.delivery.enums.PaymentStatus;
import com.speed.delivery.enums.TransactionType;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Entity defaults and lifecycle callbacks")
class EntityDefaultsAndLifecycleTest {

    private static final LocalDateTime OLD_CREATED = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime OLD_UPDATED = LocalDateTime.of(2001, 1, 1, 0, 0);

    @Test
    @DisplayName("TC-ENT-USER-HP-01: User mặc định đúng và callback cập nhật timestamp")
    void user_DefaultsAndCallbacks() {
        User user = EntityFixtures.user("entity-user@speed.vn");

        assertThat(user.getIsActive()).isTrue();
        assertThat(user.getIsVerified()).isFalse();
        assertThat(user.getRoles()).isEmpty();

        user.setCreatedAt(OLD_CREATED);
        user.setUpdatedAt(OLD_UPDATED);
        user.onCreate();

        assertThat(user.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(user.getUpdatedAt()).isAfter(OLD_UPDATED);

        user.setCreatedAt(OLD_CREATED);
        user.setUpdatedAt(OLD_UPDATED);
        user.onUpdate();

        assertThat(user.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(user.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-USER-ED-01: User giữ nguyên giá trị non-default qua callback")
    void user_NonDefaultPreserved() {
        Set<Role> roles = new HashSet<>();
        roles.add(Role.builder().name("ROLE_ADMIN").build());
        User user = EntityFixtures.user("entity-user-ed@speed.vn");
        user.setIsActive(false);
        user.setIsVerified(true);
        user.setRoles(roles);

        user.onCreate();

        assertThat(user.getIsActive()).isFalse();
        assertThat(user.getIsVerified()).isTrue();
        assertThat(user.getRoles()).containsExactlyInAnyOrderElementsOf(roles);
    }

    @Test
    @DisplayName("TC-ENT-CUS-HP-01: Customer mặc định đúng và callback cập nhật timestamp")
    void customer_DefaultsAndCallbacks() {
        Customer customer = EntityFixtures.customer(EntityFixtures.user("entity-customer@speed.vn"));

        assertThat(customer.getLoyaltyPoints()).isZero();
        assertThat(customer.getTotalOrders()).isZero();
        assertThat(customer.getTotalSpent()).isEqualByComparingTo(BigDecimal.ZERO);

        customer.setCreatedAt(OLD_CREATED);
        customer.setUpdatedAt(OLD_UPDATED);
        customer.onCreate();

        assertThat(customer.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(customer.getUpdatedAt()).isAfter(OLD_UPDATED);

        customer.setCreatedAt(OLD_CREATED);
        customer.setUpdatedAt(OLD_UPDATED);
        customer.onUpdate();

        assertThat(customer.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(customer.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-CUS-ED-01: Customer giữ nguyên giá trị non-default qua callback")
    void customer_NonDefaultPreserved() {
        Customer customer = EntityFixtures.customer(EntityFixtures.user("entity-customer-ed@speed.vn"));
        customer.setLoyaltyPoints(100);
        customer.setTotalOrders(5);
        customer.setTotalSpent(new BigDecimal("500000"));

        customer.onCreate();

        assertThat(customer.getLoyaltyPoints()).isEqualTo(100);
        assertThat(customer.getTotalOrders()).isEqualTo(5);
        assertThat(customer.getTotalSpent()).isEqualByComparingTo("500000");
    }

    @Test
    @DisplayName("TC-ENT-DRV-HP-01: Driver mặc định đúng và callback cập nhật timestamp")
    void driver_DefaultsAndCallbacks() {
        Driver driver = EntityFixtures.driver(EntityFixtures.user("entity-driver@speed.vn"));

        assertThat(driver.getVehicleType()).isEqualTo("MOTORBIKE");
        assertThat(driver.getStatus()).isEqualTo(DriverStatus.OFFLINE);
        assertThat(driver.getIsAvailable()).isFalse();
        assertThat(driver.getRating()).isEqualByComparingTo("5.00");
        assertThat(driver.getTotalDeliveries()).isZero();
        assertThat(driver.getTotalEarnings()).isEqualByComparingTo(BigDecimal.ZERO);

        driver.setCreatedAt(OLD_CREATED);
        driver.setUpdatedAt(OLD_UPDATED);
        driver.onCreate();

        assertThat(driver.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(driver.getUpdatedAt()).isAfter(OLD_UPDATED);

        driver.setCreatedAt(OLD_CREATED);
        driver.setUpdatedAt(OLD_UPDATED);
        driver.onUpdate();

        assertThat(driver.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(driver.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-DRV-ED-01: Driver giữ nguyên giá trị non-default qua callback")
    void driver_NonDefaultPreserved() {
        Driver driver = EntityFixtures.driver(EntityFixtures.user("entity-driver-ed@speed.vn"));
        driver.setVehicleType("CAR");
        driver.setStatus(DriverStatus.ONLINE);
        driver.setIsAvailable(true);
        driver.setRating(new BigDecimal("4.50"));
        driver.setTotalDeliveries(12);
        driver.setTotalEarnings(new BigDecimal("900000"));

        driver.onCreate();

        assertThat(driver.getVehicleType()).isEqualTo("CAR");
        assertThat(driver.getStatus()).isEqualTo(DriverStatus.ONLINE);
        assertThat(driver.getIsAvailable()).isTrue();
        assertThat(driver.getRating()).isEqualByComparingTo("4.50");
        assertThat(driver.getTotalDeliveries()).isEqualTo(12);
        assertThat(driver.getTotalEarnings()).isEqualByComparingTo("900000");
    }

    @Test
    @DisplayName("TC-ENT-ADR-HP-01: Address mặc định đúng và callback cập nhật timestamp")
    void address_DefaultsAndCallbacks() {
        Address address = EntityFixtures.address(
                EntityFixtures.customer(EntityFixtures.user("entity-address@speed.vn")));

        assertThat(address.getIsDefault()).isFalse();

        address.setCreatedAt(OLD_CREATED);
        address.setUpdatedAt(OLD_UPDATED);
        address.onCreate();

        assertThat(address.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(address.getUpdatedAt()).isAfter(OLD_UPDATED);

        address.setCreatedAt(OLD_CREATED);
        address.setUpdatedAt(OLD_UPDATED);
        address.onUpdate();

        assertThat(address.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(address.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-ADR-ED-01: Address giữ nguyên giá trị non-default qua callback")
    void address_NonDefaultPreserved() {
        Address address = EntityFixtures.address(
                EntityFixtures.customer(EntityFixtures.user("entity-address-ed@speed.vn")), true);
        address.setLabel("Office");
        address.setWard("Ward 2");
        address.setLatitude(10.5);
        address.setLongitude(106.5);

        address.onCreate();

        assertThat(address.getIsDefault()).isTrue();
        assertThat(address.getLabel()).isEqualTo("Office");
        assertThat(address.getWard()).isEqualTo("Ward 2");
        assertThat(address.getLatitude()).isEqualTo(10.5);
        assertThat(address.getLongitude()).isEqualTo(106.5);
    }

    @Test
    @DisplayName("TC-ENT-ORD-HP-01: Order mặc định đúng và callback cập nhật timestamp")
    void order_DefaultsAndCallbacks() {
        Order order = EntityFixtures.order(
                EntityFixtures.customer(EntityFixtures.user("entity-order@speed.vn")), "ENT-ORD-01");

        assertThat(order.getBasePrice()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order.getDistancePrice()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order.getWeightSurcharge()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order.getDiscountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order.getTotalPrice()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order.getDriverEarning()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getDeliveryType()).isEqualTo(DeliveryType.INSTANT);

        order.setCreatedAt(OLD_CREATED);
        order.setUpdatedAt(OLD_UPDATED);
        order.onCreate();

        assertThat(order.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(order.getUpdatedAt()).isAfter(OLD_UPDATED);

        order.setCreatedAt(OLD_CREATED);
        order.setUpdatedAt(OLD_UPDATED);
        order.onUpdate();

        assertThat(order.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(order.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-ORD-ED-01: Order giữ nguyên giá trị non-default qua callback")
    void order_NonDefaultPreserved() {
        Order order = EntityFixtures.order(
                EntityFixtures.customer(EntityFixtures.user("entity-order-ed@speed.vn")), "ENT-ORD-02");
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveryType(DeliveryType.SCHEDULED);
        order.setTotalPrice(new BigDecimal("25000"));

        order.onCreate();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.getDeliveryType()).isEqualTo(DeliveryType.SCHEDULED);
        assertThat(order.getTotalPrice()).isEqualByComparingTo("25000");
    }

    @Test
    @DisplayName("TC-ENT-ORH-HP-01: OrderHistory không có default và onCreate chỉ set createdAt")
    void orderHistory_DefaultsAndCallback() {
        OrderHistory history = EntityFixtures.orderHistory(
                EntityFixtures.order(
                        EntityFixtures.customer(EntityFixtures.user("entity-history@speed.vn")),
                        "ENT-ORH-01"),
                OrderStatus.PENDING);

        assertThat(history.getCreatedAt()).isNull();

        history.setCreatedAt(OLD_CREATED);
        history.onCreate();

        assertThat(history.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-ORH-ED-01: OrderHistory giữ nguyên giá trị non-default qua callback")
    void orderHistory_NonDefaultPreserved() {
        OrderHistory history = EntityFixtures.orderHistory(
                EntityFixtures.order(
                        EntityFixtures.customer(EntityFixtures.user("entity-history-ed@speed.vn")),
                        "ENT-ORH-02"),
                OrderStatus.CANCELLED);
        history.setNote("custom note");
        history.setChangedBy(99L);

        history.onCreate();

        assertThat(history.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(history.getNote()).isEqualTo("custom note");
        assertThat(history.getChangedBy()).isEqualTo(99L);
    }

    @Test
    @DisplayName("TC-ENT-PAY-HP-01: Payment mặc định đúng và callback cập nhật timestamp")
    void payment_DefaultsAndCallbacks() {
        Payment payment = EntityFixtures.payment(EntityFixtures.order(
                EntityFixtures.customer(EntityFixtures.user("entity-payment@speed.vn")), "ENT-PAY-01"));

        assertThat(payment.getPaymentMethod()).isEqualTo(PaymentMethod.CASH);
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);

        payment.setCreatedAt(OLD_CREATED);
        payment.setUpdatedAt(OLD_UPDATED);
        payment.onCreate();

        assertThat(payment.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(payment.getUpdatedAt()).isAfter(OLD_UPDATED);

        payment.setCreatedAt(OLD_CREATED);
        payment.setUpdatedAt(OLD_UPDATED);
        payment.onUpdate();

        assertThat(payment.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(payment.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-PAY-ED-01: Payment giữ nguyên giá trị non-default qua callback")
    void payment_NonDefaultPreserved() {
        Payment payment = EntityFixtures.payment(EntityFixtures.order(
                EntityFixtures.customer(EntityFixtures.user("entity-payment-ed@speed.vn")),
                "ENT-PAY-02"));
        payment.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        payment.setPaymentStatus(PaymentStatus.COMPLETED);
        payment.setTransactionId("txn-99");

        payment.onCreate();

        assertThat(payment.getPaymentMethod()).isEqualTo(PaymentMethod.BANK_TRANSFER);
        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(payment.getTransactionId()).isEqualTo("txn-99");
    }

    @Test
    @DisplayName("TC-ENT-TXN-HP-01: Transaction không có default và onCreate chỉ set createdAt")
    void transaction_DefaultsAndCallback() {
        Transaction transaction = EntityFixtures.transaction(
                EntityFixtures.wallet(EntityFixtures.driver(
                        EntityFixtures.user("entity-transaction@speed.vn"))),
                TransactionType.EARNING);

        assertThat(transaction.getCreatedAt()).isNull();

        transaction.setCreatedAt(OLD_CREATED);
        transaction.onCreate();

        assertThat(transaction.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-TXN-ED-01: Transaction giữ nguyên giá trị non-default qua callback")
    void transaction_NonDefaultPreserved() {
        Transaction transaction = EntityFixtures.transaction(
                EntityFixtures.wallet(EntityFixtures.driver(
                        EntityFixtures.user("entity-transaction-ed@speed.vn"))),
                TransactionType.WITHDRAWAL);
        transaction.setAmount(new BigDecimal("50000"));
        transaction.setBalanceAfter(new BigDecimal("150000"));
        transaction.setDescription("custom transaction");

        transaction.onCreate();

        assertThat(transaction.getType()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(transaction.getAmount()).isEqualByComparingTo("50000");
        assertThat(transaction.getBalanceAfter()).isEqualByComparingTo("150000");
        assertThat(transaction.getDescription()).isEqualTo("custom transaction");
    }

    @Test
    @DisplayName("TC-ENT-WAL-HP-01: Wallet mặc định đúng và callback cập nhật timestamp")
    void wallet_DefaultsAndCallbacks() {
        Wallet wallet = EntityFixtures.wallet(EntityFixtures.driver(
                EntityFixtures.user("entity-wallet@speed.vn")));

        assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);

        wallet.setCreatedAt(OLD_CREATED);
        wallet.setUpdatedAt(OLD_UPDATED);
        wallet.onCreate();

        assertThat(wallet.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(wallet.getUpdatedAt()).isAfter(OLD_UPDATED);

        wallet.setCreatedAt(OLD_CREATED);
        wallet.setUpdatedAt(OLD_UPDATED);
        wallet.onUpdate();

        assertThat(wallet.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(wallet.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-WAL-ED-01: Wallet giữ nguyên số dư non-default qua callback")
    void wallet_NonDefaultPreserved() {
        Wallet wallet = EntityFixtures.wallet(EntityFixtures.driver(
                EntityFixtures.user("entity-wallet-ed@speed.vn")));
        wallet.setBalance(new BigDecimal("750000"));

        wallet.onCreate();

        assertThat(wallet.getBalance()).isEqualByComparingTo("750000");
    }

    @Test
    @DisplayName("TC-ENT-VCH-HP-01: Voucher mặc định đúng và callback cập nhật timestamp")
    void voucher_DefaultsAndCallbacks() {
        Voucher voucher = EntityFixtures.voucher("ENT-VCH-01",
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 12, 31, 23, 59));

        assertThat(voucher.getDiscountType()).isEqualTo(DiscountType.PERCENTAGE);
        assertThat(voucher.getMinOrderValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(voucher.getUsageLimit()).isEqualTo(100);
        assertThat(voucher.getUsedCount()).isZero();
        assertThat(voucher.getIsActive()).isTrue();

        voucher.setCreatedAt(OLD_CREATED);
        voucher.setUpdatedAt(OLD_UPDATED);
        voucher.onCreate();

        assertThat(voucher.getCreatedAt()).isAfter(OLD_CREATED);
        assertThat(voucher.getUpdatedAt()).isAfter(OLD_UPDATED);

        voucher.setCreatedAt(OLD_CREATED);
        voucher.setUpdatedAt(OLD_UPDATED);
        voucher.onUpdate();

        assertThat(voucher.getCreatedAt()).isEqualTo(OLD_CREATED);
        assertThat(voucher.getUpdatedAt()).isAfter(OLD_UPDATED);
    }

    @Test
    @DisplayName("TC-ENT-VCH-ED-01: Voucher giữ nguyên giá trị non-default qua callback")
    void voucher_NonDefaultPreserved() {
        Voucher voucher = EntityFixtures.voucher("ENT-VCH-02",
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 12, 31, 23, 59));
        voucher.setDiscountType(DiscountType.FIXED);
        voucher.setMinOrderValue(new BigDecimal("50000"));
        voucher.setUsageLimit(10);
        voucher.setUsedCount(2);
        voucher.setIsActive(false);

        voucher.onCreate();

        assertThat(voucher.getDiscountType()).isEqualTo(DiscountType.FIXED);
        assertThat(voucher.getMinOrderValue()).isEqualByComparingTo("50000");
        assertThat(voucher.getUsageLimit()).isEqualTo(10);
        assertThat(voucher.getUsedCount()).isEqualTo(2);
        assertThat(voucher.getIsActive()).isFalse();
    }

    @Test
    @DisplayName("TC-ENT-REV-HP-01: Review không có default và onCreate chỉ set createdAt")
    void review_DefaultsAndCallback() {
        Customer customer = EntityFixtures.customer(EntityFixtures.user("entity-review@speed.vn"));
        Driver driver = EntityFixtures.driver(EntityFixtures.user("entity-review-driver@speed.vn"));
        Review review = EntityFixtures.review(
                EntityFixtures.order(customer, "ENT-REV-01"), customer, driver, 5);

        assertThat(review.getCreatedAt()).isNull();

        review.setCreatedAt(OLD_CREATED);
        review.onCreate();

        assertThat(review.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-REV-ED-01: Review giữ nguyên giá trị non-default qua callback")
    void review_NonDefaultPreserved() {
        Customer customer = EntityFixtures.customer(EntityFixtures.user("entity-review-ed@speed.vn"));
        Driver driver = EntityFixtures.driver(EntityFixtures.user("entity-review-ed-driver@speed.vn"));
        Review review = EntityFixtures.review(
                EntityFixtures.order(customer, "ENT-REV-02"), customer, driver, 3);
        review.setComment("custom review");

        review.onCreate();

        assertThat(review.getRating()).isEqualTo(3);
        assertThat(review.getComment()).isEqualTo("custom review");
    }

    @Test
    @DisplayName("TC-ENT-NTF-HP-01: Notification mặc định đúng và onCreate chỉ set createdAt")
    void notification_DefaultsAndCallback() {
        Notification notification = EntityFixtures.notification(
                EntityFixtures.user("entity-notification@speed.vn"), "Title");

        assertThat(notification.getType()).isEqualTo(NotificationType.SYSTEM);
        assertThat(notification.getIsRead()).isFalse();
        assertThat(notification.getCreatedAt()).isNull();

        notification.setCreatedAt(OLD_CREATED);
        notification.onCreate();

        assertThat(notification.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-NTF-ED-01: Notification giữ nguyên giá trị non-default qua callback")
    void notification_NonDefaultPreserved() {
        Notification notification = EntityFixtures.notification(
                EntityFixtures.user("entity-notification-ed@speed.vn"), "Title");
        notification.setType(NotificationType.ORDER);
        notification.setIsRead(true);
        notification.setReferenceId(42L);

        notification.onCreate();

        assertThat(notification.getType()).isEqualTo(NotificationType.ORDER);
        assertThat(notification.getIsRead()).isTrue();
        assertThat(notification.getReferenceId()).isEqualTo(42L);
    }

    @Test
    @DisplayName("TC-ENT-OTP-HP-01: OtpCode mặc định đúng và onCreate chỉ set createdAt")
    void otpCode_DefaultsAndCallback() {
        OtpCode otpCode = EntityFixtures.otpCode(
                EntityFixtures.user("entity-otp@speed.vn"), "123456");

        assertThat(otpCode.getPurpose()).isEqualTo("PASSWORD_RESET");
        assertThat(otpCode.getIsUsed()).isFalse();
        assertThat(otpCode.getCreatedAt()).isNull();

        otpCode.setCreatedAt(OLD_CREATED);
        otpCode.onCreate();

        assertThat(otpCode.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-OTP-ED-01: OtpCode giữ nguyên giá trị non-default qua callback")
    void otpCode_NonDefaultPreserved() {
        OtpCode otpCode = EntityFixtures.otpCode(
                EntityFixtures.user("entity-otp-ed@speed.vn"), "654321", "EMAIL_VERIFICATION");
        otpCode.setIsUsed(true);

        otpCode.onCreate();

        assertThat(otpCode.getPurpose()).isEqualTo("EMAIL_VERIFICATION");
        assertThat(otpCode.getIsUsed()).isTrue();
        assertThat(otpCode.getCode()).isEqualTo("654321");
    }

    @Test
    @DisplayName("TC-ENT-RFT-HP-01: RefreshToken mặc định đúng và onCreate chỉ set createdAt")
    void refreshToken_DefaultsAndCallback() {
        RefreshToken refreshToken = EntityFixtures.refreshToken(
                EntityFixtures.user("entity-refresh@speed.vn"), "entity-refresh-token");

        assertThat(refreshToken.getIsRevoked()).isFalse();
        assertThat(refreshToken.getCreatedAt()).isNull();

        refreshToken.setCreatedAt(OLD_CREATED);
        refreshToken.onCreate();

        assertThat(refreshToken.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-RFT-ED-01: RefreshToken giữ nguyên trạng thái revoked qua callback")
    void refreshToken_NonDefaultPreserved() {
        RefreshToken refreshToken = EntityFixtures.refreshToken(
                EntityFixtures.user("entity-refresh-ed@speed.vn"), "entity-revoked-token");
        refreshToken.setIsRevoked(true);

        refreshToken.onCreate();

        assertThat(refreshToken.getIsRevoked()).isTrue();
        assertThat(refreshToken.getToken()).isEqualTo("entity-revoked-token");
    }

    @Test
    @DisplayName("TC-ENT-ROL-HP-01: Role không có default và onCreate chỉ set createdAt")
    void role_DefaultsAndCallback() {
        Role role = EntityFixtures.role("ROLE_CUSTOMER");

        assertThat(role.getCreatedAt()).isNull();

        role.setCreatedAt(OLD_CREATED);
        role.onCreate();

        assertThat(role.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-ROL-ED-01: Role giữ nguyên giá trị non-default qua callback")
    void role_NonDefaultPreserved() {
        Role role = EntityFixtures.role("ROLE_DRIVER");
        role.setDescription("custom description");

        role.onCreate();

        assertThat(role.getName()).isEqualTo("ROLE_DRIVER");
        assertThat(role.getDescription()).isEqualTo("custom description");
    }

    @Test
    @DisplayName("TC-ENT-LOG-HP-01: Log không có default và onCreate chỉ set createdAt")
    void log_DefaultsAndCallback() {
        Log log = EntityFixtures.log("CREATE_ORDER");

        assertThat(log.getCreatedAt()).isNull();

        log.setCreatedAt(OLD_CREATED);
        log.onCreate();

        assertThat(log.getCreatedAt()).isAfter(OLD_CREATED);
    }

    @Test
    @DisplayName("TC-ENT-LOG-ED-01: Log giữ nguyên giá trị non-default qua callback")
    void log_NonDefaultPreserved() {
        Log log = EntityFixtures.log("DELETE_ORDER");
        log.setDetails("custom details");
        log.setIpAddress("10.0.0.1");

        log.onCreate();

        assertThat(log.getAction()).isEqualTo("DELETE_ORDER");
        assertThat(log.getDetails()).isEqualTo("custom details");
        assertThat(log.getIpAddress()).isEqualTo("10.0.0.1");
    }
}
