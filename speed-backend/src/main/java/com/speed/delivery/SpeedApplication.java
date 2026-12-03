package com.speed.delivery;

import com.speed.delivery.config.DistancePolicy;
import com.speed.delivery.config.PricingPolicy;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Speed Delivery Application - Entry point.
 *
 * <p>Hệ thống giao hàng nhanh theo mô hình GrabExpress/Ahamove.
 * Đề tài: "Nghiên cứu và ứng dụng kỹ thuật Mocking trong kiểm thử đơn vị (Unit Testing) phần mềm."</p>
 *
 * @author Speed Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableConfigurationProperties({DistancePolicy.class, PricingPolicy.class})
public class SpeedApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpeedApplication.class, args);
    }
}
