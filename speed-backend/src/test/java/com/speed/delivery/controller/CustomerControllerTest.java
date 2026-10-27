package com.speed.delivery.controller;

import com.speed.delivery.dto.request.AddressRequest;
import com.speed.delivery.dto.response.AddressResponse;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerController Unit Tests")
class CustomerControllerTest extends ControllerTestSupport {

    private static final String VALID_ADDRESS = """
            {"label":"Home","contactName":"Nguyen Van Test","contactPhone":"0901234567",\
            "addressLine":"123 Le Loi","ward":"Ben Nghe","district":"Quan 1","city":"TP.HCM",\
            "latitude":10.7769,"longitude":106.7009,"isDefault":true}""";
    private static final String ADDRESS_WITHOUT_CONTACT_NAME = """
            {"label":"Home","contactName":"","contactPhone":"0901234567",\
            "addressLine":"123 Le Loi","ward":"Ben Nghe","district":"Quan 1","city":"TP.HCM",\
            "latitude":10.7769,"longitude":106.7009,"isDefault":true}""";

    @Mock
    private CustomerService customerService;

    @InjectMocks
    private CustomerController customerController;

    private MockMvc mockMvc;
    private AddressResponse addressResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(customerController);
        addressResponse = AddressResponse.builder()
                .id(7L)
                .contactName("Nguyen Van Test")
                .contactPhone("0901234567")
                .addressLine("123 Le Loi")
                .isDefault(true)
                .build();
    }

    @Test
    @DisplayName("CU-TC01: Lấy danh sách địa chỉ trả 200 với dữ liệu")
    void getAddresses_Success() throws Exception {
        given(customerService.getAddresses(1L)).willReturn(List.of(addressResponse));

        mockMvc.perform(get("/customers/1/addresses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data[0].id").value(7))
                .andExpect(jsonPath("$.timestamp").exists());

        then(customerService).should().getAddresses(1L);
        then(customerService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("CU-TC02: Thêm địa chỉ trả 201 và delegate AddressRequest")
    void addAddress_Success() throws Exception {
        given(customerService.addAddress(eq(1L), any(AddressRequest.class))).willReturn(addressResponse);

        mockMvc.perform(post("/customers/1/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ADDRESS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thêm địa chỉ thành công"))
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<AddressRequest> captor = ArgumentCaptor.forClass(AddressRequest.class);
        then(customerService).should().addAddress(eq(1L), captor.capture());
        then(customerService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getContactName()).isEqualTo("Nguyen Van Test");
        assertThat(captor.getValue().getAddressLine()).isEqualTo("123 Le Loi");
        assertThat(captor.getValue().getIsDefault()).isTrue();
    }

    @Test
    @DisplayName("CU-TC03: Cập nhật địa chỉ trả 200 và delegate đúng id")
    void updateAddress_Success() throws Exception {
        given(customerService.updateAddress(eq(1L), eq(7L), any(AddressRequest.class)))
                .willReturn(addressResponse);

        mockMvc.perform(put("/customers/1/addresses/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ADDRESS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<AddressRequest> captor = ArgumentCaptor.forClass(AddressRequest.class);
        then(customerService).should().updateAddress(eq(1L), eq(7L), captor.capture());
        then(customerService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getContactPhone()).isEqualTo("0901234567");
        assertThat(captor.getValue().getWard()).isEqualTo("Ben Nghe");
    }

    @Test
    @DisplayName("CU-TC04: Xóa địa chỉ trả 200, không có data")
    void deleteAddress_Success() throws Exception {
        mockMvc.perform(delete("/customers/1/addresses/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Xóa địa chỉ thành công"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(customerService).should().deleteAddress(1L, 7L);
        then(customerService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("CU-TC05: Tên liên hệ trống trả 400 và không gọi service")
    void addAddress_BlankContactName() throws Exception {
        mockMvc.perform(post("/customers/1/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_WITHOUT_CONTACT_NAME))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.contactName").value("Tên liên hệ không được để trống"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(customerService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("CU-TC06: Danh sách địa chỉ rỗng trả 200 với mảng rỗng")
    void getAddresses_Empty() throws Exception {
        given(customerService.getAddresses(1L)).willReturn(List.of());

        mockMvc.perform(get("/customers/1/addresses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.timestamp").exists());

        then(customerService).should().getAddresses(1L);
        then(customerService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("CU-TC07: Địa chỉ không tồn tại trả 404 và không gọi method khác")
    void updateAddress_NotFound() throws Exception {
        given(customerService.updateAddress(eq(1L), eq(2L), any(AddressRequest.class)))
                .willThrow(new ResourceNotFoundException("Address not found"));

        mockMvc.perform(put("/customers/1/addresses/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ADDRESS))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Address not found"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(customerService).should().updateAddress(eq(1L), eq(2L), any(AddressRequest.class));
        then(customerService).shouldHaveNoMoreInteractions();
    }
}
