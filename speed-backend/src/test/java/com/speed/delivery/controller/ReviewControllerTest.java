package com.speed.delivery.controller;

import com.speed.delivery.dto.response.ReviewResponse;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReviewController Unit Tests")
class ReviewControllerTest extends ControllerTestSupport {

    @Mock
    private ReviewService reviewService;

    @InjectMocks
    private ReviewController reviewController;

    private MockMvc mockMvc;
    private Pageable pageable;
    private ReviewResponse reviewResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(reviewController);
        pageable = PageRequest.of(0, 10);
        reviewResponse = ReviewResponse.builder()
                .id(11L)
                .orderId(42L)
                .rating(5)
                .comment("Great")
                .build();
    }

    @Test
    @DisplayName("RE-TC01: Tạo đánh giá trả 201 với ReviewResponse")
    void createReview_Success() throws Exception {
        given(reviewService.createReview(1L, 42L, 5, "Great")).willReturn(reviewResponse);

        mockMvc.perform(post("/reviews")
                        .param("customerId", "1")
                        .param("orderId", "42")
                        .param("rating", "5")
                        .param("comment", "Great"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đánh giá thành công"))
                .andExpect(jsonPath("$.data.id").value(11))
                .andExpect(jsonPath("$.data.rating").value(5))
                .andExpect(jsonPath("$.timestamp").exists());

        then(reviewService).should().createReview(1L, 42L, 5, "Great");
        then(reviewService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("RE-TC02: Đánh giá của đơn hàng trả 200 với ReviewResponse")
    void getOrderReview_Success() throws Exception {
        given(reviewService.getOrderReview(42L)).willReturn(reviewResponse);

        mockMvc.perform(get("/reviews/order/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(11))
                .andExpect(jsonPath("$.timestamp").exists());

        then(reviewService).should().getOrderReview(42L);
        then(reviewService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("RE-TC03: Đánh giá của tài xế trả 200 với Page đúng tham số")
    void getDriverReviews_Success() throws Exception {
        given(reviewService.getDriverReviews(3L, pageable))
                .willReturn(new PageImpl<>(List.of(reviewResponse), pageable, 1));

        mockMvc.perform(get("/reviews/driver/3").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(11))
                .andExpect(jsonPath("$.timestamp").exists());

        then(reviewService).should().getDriverReviews(3L, PageRequest.of(0, 10));
        then(reviewService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("RE-TC04: Rating ngoài 1..5 trả 400 với message BadRequestException")
    void createReview_InvalidRating() throws Exception {
        given(reviewService.createReview(1L, 42L, 6, null))
                .willThrow(new BadRequestException("Đánh giá phải từ 1 đến 5 sao"));

        mockMvc.perform(post("/reviews")
                        .param("customerId", "1")
                        .param("orderId", "42")
                        .param("rating", "6"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Đánh giá phải từ 1 đến 5 sao"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(reviewService).should().createReview(1L, 42L, 6, null);
    }

    @Test
    @DisplayName("RE-TC05: Danh sách đánh giá rỗng trả 200 với Page rỗng")
    void getDriverReviews_Empty() throws Exception {
        given(reviewService.getDriverReviews(3L, pageable))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        mockMvc.perform(get("/reviews/driver/3").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.timestamp").exists());

        then(reviewService).should().getDriverReviews(3L, PageRequest.of(0, 10));
        then(reviewService).shouldHaveNoMoreInteractions();
    }
}
