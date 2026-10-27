package com.speed.delivery.support;

import com.speed.delivery.entity.Address;
import com.speed.delivery.entity.Customer;
import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Log;
import com.speed.delivery.entity.Notification;
import com.speed.delivery.entity.Order;
import com.speed.delivery.entity.OrderHistory;
import com.speed.delivery.entity.OtpCode;
import com.speed.delivery.entity.Payment;
import com.speed.delivery.entity.RefreshToken;
import com.speed.delivery.entity.Review;
import com.speed.delivery.entity.Role;
import com.speed.delivery.entity.Transaction;
import com.speed.delivery.entity.User;
import com.speed.delivery.entity.Voucher;
import com.speed.delivery.entity.Wallet;
import com.speed.delivery.enums.OrderStatus;
import com.speed.delivery.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fixture builder cho entity: mỗi lần gọi trả instance mới, không giữ static mutable state.
 */
public final class EntityFixtures {

    private EntityFixtures() {
    }

    public static User user(String email) {
        return user(email, phoneFor(email));
    }

    private static String phoneFor(String email) {
        return String.format("09%08d", Math.floorMod(email.hashCode(), 100_000_000));
    }

    public static User user(String email, String phone) {
        return User.builder()
                .email(email)
                .password("encoded-password")
                .fullName("Nguyen Van Test")
                .phone(phone)
                .build();
    }

    public static Role role(String name) {
        return Role.builder()
                .name(name)
                .description(name + " role")
                .build();
    }

    public static Customer customer(User user) {
        return Customer.builder()
                .user(user)
                .build();
    }

    public static Driver driver(User user) {
        return Driver.builder()
                .user(user)
                .build();
    }

    public static Address address(Customer customer) {
        return addressBuilder(customer).build();
    }

    public static Address address(Customer customer, boolean isDefault) {
        return addressBuilder(customer).isDefault(isDefault).build();
    }

    private static Address.AddressBuilder addressBuilder(Customer customer) {
        return Address.builder()
                .customer(customer)
                .label("Home")
                .contactName("Nguyen Van Test")
                .contactPhone("0901234567")
                .addressLine("123 Le Loi")
                .ward("Ben Nghe")
                .district("Quan 1")
                .city("TP.HCM");
    }

    public static Wallet wallet(Driver driver) {
        return Wallet.builder()
                .driver(driver)
                .build();
    }

    public static Order order(Customer customer, String orderCode) {
        return Order.builder()
                .orderCode(orderCode)
                .customer(customer)
                .pickupAddress("1 Nguyen Hue")
                .pickupContactName("Nguyen Van Sender")
                .pickupContactPhone("0901234567")
                .deliveryAddress("2 Le Loi")
                .deliveryContactName("Tran Thi Receiver")
                .deliveryContactPhone("0912345678")
                .build();
    }

    public static OrderHistory orderHistory(Order order, OrderStatus status) {
        return OrderHistory.builder()
                .order(order)
                .status(status)
                .note("status changed")
                .changedBy(1L)
                .build();
    }

    public static Payment payment(Order order) {
        return Payment.builder()
                .order(order)
                .amount(new BigDecimal("25000"))
                .build();
    }

    public static Transaction transaction(Wallet wallet, TransactionType type) {
        return Transaction.builder()
                .wallet(wallet)
                .type(type)
                .amount(new BigDecimal("10000"))
                .balanceAfter(new BigDecimal("10000"))
                .description("transaction")
                .build();
    }

    public static Voucher voucher(String code, LocalDateTime startDate, LocalDateTime endDate) {
        return Voucher.builder()
                .code(code)
                .description("voucher " + code)
                .discountValue(new BigDecimal("10"))
                .startDate(startDate)
                .endDate(endDate)
                .build();
    }

    public static Review review(Order order, Customer customer, Driver driver, int rating) {
        return Review.builder()
                .order(order)
                .customer(customer)
                .driver(driver)
                .rating(rating)
                .comment("review " + rating)
                .build();
    }

    public static Notification notification(User user, String title) {
        return Notification.builder()
                .user(user)
                .title(title)
                .message("notification message")
                .build();
    }

    public static OtpCode otpCode(User user, String code) {
        return otpCodeBuilder(user, code).build();
    }

    public static OtpCode otpCode(User user, String code, String purpose) {
        return otpCodeBuilder(user, code).purpose(purpose).build();
    }

    private static OtpCode.OtpCodeBuilder otpCodeBuilder(User user, String code) {
        return OtpCode.builder()
                .user(user)
                .code(code)
                .expiresAt(LocalDateTime.now().plusMinutes(5));
    }

    public static RefreshToken refreshToken(User user, String token) {
        return RefreshToken.builder()
                .user(user)
                .token(token)
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();
    }

    public static Log log(String action) {
        return Log.builder()
                .action(action)
                .entityType("Order")
                .entityId(42L)
                .details("log details")
                .ipAddress("127.0.0.1")
                .build();
    }
}
