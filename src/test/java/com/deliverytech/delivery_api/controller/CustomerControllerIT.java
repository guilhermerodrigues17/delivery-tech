package com.deliverytech.delivery_api.controller;

import com.deliverytech.delivery_api.BaseIntegrationTest;
import com.deliverytech.delivery_api.dto.request.CustomerRequestDto;
import com.deliverytech.delivery_api.model.Customer;
import com.deliverytech.delivery_api.model.Order;
import com.deliverytech.delivery_api.model.Restaurant;
import com.deliverytech.delivery_api.model.User;
import com.deliverytech.delivery_api.model.enums.ErrorCode;
import com.deliverytech.delivery_api.model.enums.OrderStatus;
import com.deliverytech.delivery_api.model.enums.Role;
import com.deliverytech.delivery_api.repository.CustomerRepository;
import com.deliverytech.delivery_api.repository.OrderRepository;
import com.deliverytech.delivery_api.repository.RestaurantRepository;
import com.deliverytech.delivery_api.repository.UserRepository;
import com.deliverytech.delivery_api.security.SecurityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CustomerControllerIT extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private SecurityService securityService;

    private User userA;
    private Customer customerA;
    private User userB;
    private Customer customerB;

    @BeforeEach
    void createCommonData() {
        customerA = new Customer();
        customerA.setName("Customer A");
        customerA.setEmail("userA@email.com");
        customerA.setAddress("Rua A");
        customerA.setPhoneNumber("111111111");
        customerA.setActive(true);
        customerA = customerRepository.saveAndFlush(customerA);

        customerB = new Customer();
        customerB.setName("Customer B");
        customerB.setEmail("userB@email.com");
        customerB.setAddress("Rua B");
        customerB.setPhoneNumber("222222222");
        customerB.setActive(true);
        customerB = customerRepository.saveAndFlush(customerB);

        userA = new User();
        userA.setName("User A");
        userA.setEmail("userA@email.com");
        userA.setPassword(passwordEncoder.encode("123"));
        userA.setRole(Role.CUSTOMER);
        userA.setActive(true);

        userB = new User();
        userB.setName("User B");
        userB.setEmail("userB@email.com");
        userB.setPassword(passwordEncoder.encode("123"));
        userB.setRole(Role.CUSTOMER);
        userB.setActive(true);
        userRepository.saveAllAndFlush(List.of(userA, userB));
    }

    @Nested
    @DisplayName("GET /customers/{id} tests")
    class GetCustomerByIdTests {

        @Test
        @DisplayName("Should return 403 - Forbidden when getting another customer data")
        @WithMockUser(username = "userB@email.com", roles = "CUSTOMER")
        void should_ReturnForbidden_When_GettingAnotherCustomerData() throws Exception {
            mockMvc.perform(get("/customers/{id}", customerA.getId()))
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 404 - Not Found when customer ID not exists")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnResourceNotFound_When_CustomerIdNotExists() throws Exception {
            mockMvc.perform(get("/customers/{id}", UUID.randomUUID().toString()))
                    .andExpect(status().isNotFound())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.RESOURCE_NOT_FOUND.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 200 - OK when getting own data")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnOK_When_GettingOwnData() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userA));

            mockMvc.perform(get("/customers/{id}", customerA.getId()))
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.data.id", is(customerA.getId().toString())))
                    .andExpect(jsonPath("$.data.email", is("userA@email.com")));
        }

        @Test
        @DisplayName("Should return 200 - OK when admin gets any customer data")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnOK_When_AdminGetsAnyCustomerData() throws Exception {
            mockMvc.perform(get("/customers/{id}", customerA.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id", is(customerA.getId().toString())));

            mockMvc.perform(get("/customers/{id}", customerB.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id", is(customerB.getId().toString())));
        }
    }

    @Nested
    @DisplayName("GET /customers tests")
    class FindAllTests {

        @Test
        @DisplayName("Should return all active customers when user is admin")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnAllActiveCustomers_When_UserIsAdmin() throws Exception {
            mockMvc.perform(get("/customers"))
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.content", notNullValue()));
        }

        @Test
        @DisplayName("Should return 401 - Unauthorized when user is not authenticated")
        void should_ReturnUnauthorized_When_UserIsNotAuthenticated() throws Exception {
            mockMvc.perform(get("/customers"))
                    .andExpect(status().isUnauthorized())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.UNAUTHORIZED_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.UNAUTHORIZED_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 403 - Forbidden when user is not admin")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnForbidden_When_UserIsNotAdmin() throws Exception {
            mockMvc.perform(get("/customers"))
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }
    }

    @Nested
    @DisplayName("GET /customers/{customerId}/orders tests")
    class FindOrdersByCustomerIdTests {

        private Restaurant restaurant;
        private Order orderForCustomerA;

        @BeforeEach
        void setUp() {
            restaurant = new Restaurant();
            restaurant.setName("Test Restaurant");
            restaurant.setCategory("BRASILEIRA");
            restaurant.setAddress("Address A");
            restaurant.setPhoneNumber("333333333");
            restaurant.setDeliveryTax(new BigDecimal("10.00"));
            restaurant.setActive(true);
            restaurant = restaurantRepository.saveAndFlush(restaurant);

            orderForCustomerA = new Order();
            orderForCustomerA.setCustomer(customerA);
            orderForCustomerA.setRestaurant(restaurant);
            orderForCustomerA.setDeliveryAddress(customerA.getAddress());
            orderForCustomerA.setDeliveryTax(restaurant.getDeliveryTax());
            orderForCustomerA.setStatus(OrderStatus.DELIVERED);
            orderForCustomerA.setSubtotal(new BigDecimal("50.00"));
            orderForCustomerA.setTotal(new BigDecimal("60.00"));
            orderForCustomerA = orderRepository.saveAndFlush(orderForCustomerA);
        }

        @Test
        @DisplayName("Should return 401 - Unauthorized when not authenticated")
        void should_ReturnUnauthorized_When_NotAuthenticated() throws Exception {

            mockMvc.perform(get("/customers/{id}/orders", customerA.getId()))
                    .andExpect(status().isUnauthorized())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.UNAUTHORIZED_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.UNAUTHORIZED_ERROR.getDefaultMessage())));
        }

        @Test
        @DisplayName("Should return 403 - Forbidden when CUSTOMER gets another customer's orders")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnForbidden_When_GettingAnotherCustomersOrders() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userB));

            mockMvc.perform(get("/customers/{id}/orders", customerA.getId()))
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())));
        }

        @Test
        @DisplayName("Should return 404 - Not Found when ADMIN requests orders for non-existent customer")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnResourceNotFound_When_AdminRequestsNonExistentCustomer() throws Exception {

            mockMvc.perform(get("/customers/{id}/orders", UUID.randomUUID().toString()))
                    .andExpect(status().isNotFound())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.RESOURCE_NOT_FOUND.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage())));
        }

        @Test
        @DisplayName("Should return 200 - OK (and Paged Response) when CUSTOMER gets their own orders")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnOk_When_CustomerGetsOwnOrders() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userA));

            mockMvc.perform(get("/customers/{id}/orders", customerA.getId())
                            .param("page", "0")
                            .param("size", "10")
                    )
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.content", notNullValue()))
                    .andExpect(jsonPath("$.page.totalElements", is(1)))
                    .andExpect(jsonPath("$.page.totalPages", is(1)))

                    .andExpect(jsonPath("$.content[0].id", is(orderForCustomerA.getId().toString())))
                    .andExpect(jsonPath("$.content[0].restaurantName", is(restaurant.getName())))
                    .andExpect(jsonPath("$.content[0].status", is(OrderStatus.DELIVERED.name())));
        }

        @Test
        @DisplayName("Should return 200 - OK (and Paged Response) when ADMIN gets any customer's orders")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnOk_When_AdminGetsAnyCustomersOrders() throws Exception {
            mockMvc.perform(get("/customers/{id}/orders", customerA.getId()))
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.content[0].id", is(orderForCustomerA.getId().toString())))
                    .andExpect(jsonPath("$.content[0].restaurantName", is(restaurant.getName())))
                    .andExpect(jsonPath("$.content[0].status", is(OrderStatus.DELIVERED.name())));
        }
    }

    @Nested
    @DisplayName("POST /customers tests")
    class CreateCustomerTests {

        private CustomerRequestDto validDto;

        @BeforeEach
        void setUp() {
            validDto = new CustomerRequestDto();
            validDto.setName("Customer");
            validDto.setEmail("customer@email.com");
            validDto.setAddress("Rua B, 200");
            validDto.setPhoneNumber("11987654321");
        }

        @Test
        @DisplayName("Should return 401 - Unauthorized when not authenticated")
        void should_ReturnUnauthorized_When_NotAuthenticated() throws Exception {
            String jsonBody = objectMapper.writeValueAsString(validDto);

            mockMvc.perform(
                            post("/customers")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isUnauthorized())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.UNAUTHORIZED_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.UNAUTHORIZED_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }


        @Test
        @DisplayName("Should return 403 Forbidden when authenticated as CUSTOMER")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnForbidden_When_RoleIsCustomer() throws Exception {
            String jsonBody = objectMapper.writeValueAsString(validDto);

            mockMvc.perform(
                            post("/customers")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 400 - Bad Request when email is invalid")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnBadRequest_When_EmailIsInvalid() throws Exception {
            validDto.setEmail("invalid-email.com");
            String jsonBody = objectMapper.writeValueAsString(validDto);

            mockMvc.perform(
                            post("/customers")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success", is(false)))

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.VALIDATION_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.VALIDATION_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()))
                    .andExpect(jsonPath("$.error.details", containsString("E-mail inválido")));
        }


        @Test
        @DisplayName("Should return 409 - Conflict when email is duplicated")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnConflict_When_EmailIsDuplicated() throws Exception {
            Customer existingCustomer = new Customer();
            existingCustomer.setName("Customer B");
            existingCustomer.setEmail("customer@email.com");
            existingCustomer.setAddress("Rua A, 100");
            existingCustomer.setPhoneNumber("11000000000");
            existingCustomer.setActive(true);
            customerRepository.saveAndFlush(existingCustomer);

            String jsonBody = objectMapper.writeValueAsString(validDto);

            mockMvc.perform(
                            post("/customers")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isConflict())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.CONFLICT_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.CONFLICT_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()))
                    .andExpect(jsonPath("$.error.details", is("E-mail já está em uso")));
        }

        @Test
        @DisplayName("Should return 201 - Created when data is valid")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnCreated_When_DataIsValid() throws Exception {
            String jsonBody = objectMapper.writeValueAsString(validDto);

            mockMvc.perform(
                            post("/customers")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isCreated())

                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.message", is("Cliente criado com sucesso")))

                    .andExpect(jsonPath("$.data.id", notNullValue()))
                    .andExpect(jsonPath("$.data.email", is(validDto.getEmail())))
                    .andExpect(jsonPath("$.data.name", is(validDto.getName())))
                    .andExpect(jsonPath("$.data.phoneNumber", is("11987654321")))

                    .andExpect(header().exists("Location"))
                    .andExpect(header().string("Location", containsString("/customers/")));
        }
    }

    @Nested
    @DisplayName("PUT /customers/{id} tests")
    class UpdateCustomerTests {

        private CustomerRequestDto updateDto;

        @BeforeEach
        void setUp() {
            updateDto = new CustomerRequestDto();
            updateDto.setName("Updated");
            updateDto.setEmail("updated@email.com");
            updateDto.setAddress("Updated, 1000");
            updateDto.setPhoneNumber("11900000000");
        }

        @Test
        @DisplayName("Should return 401 - Unauthorized when not authenticated")
        void should_ReturnUnauthorized_When_NotAuthenticated() throws Exception {
            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", customerA.getId())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isUnauthorized())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.UNAUTHORIZED_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.UNAUTHORIZED_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 403 - Forbidden when customer is not owner")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnForbidden_When_CustomerIsNotOwner() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userB));

            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", customerA.getId())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }


        @Test
        @DisplayName("Should return 400 - Bad Request when ADMIN sends invalid data")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnBadRequest_When_AdminSendsInvalidData() throws Exception {
            updateDto.setEmail("email");
            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", customerA.getId())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isBadRequest())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.VALIDATION_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.VALIDATION_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()))
                    .andExpect(jsonPath("$.error.details", containsString("E-mail inválido")));
        }

        @Test
        @DisplayName("Should return 404 - Not Found when ADMIN updates non-existent customer")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnResourceNotFound_When_AdminUpdatesNonExistentCustomer() throws Exception {
            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", UUID.randomUUID().toString())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isNotFound())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.RESOURCE_NOT_FOUND.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 409 - Conflict when ADMIN updates email to a duplicated one")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnConflict_When_AdminUpdatesToDuplicatedEmail() throws Exception {
            updateDto.setEmail(customerB.getEmail());
            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", customerA.getId())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isConflict())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.CONFLICT_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.CONFLICT_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()))
                    .andExpect(jsonPath("$.error.details", is("E-mail já está em uso")));
        }

        @Test
        @DisplayName("Should return 200 OK when CUSTOMER updates their own data")
        @WithMockUser(roles = "CUSTOMER")
        void should_Return200_When_CustomerUpdatesOwnData() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userA));

            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", customerA.getId())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.success", is(true)))
                    .andExpect(jsonPath("$.message", is("Dados atualizados com sucesso")))

                    .andExpect(jsonPath("$.data.id", is(customerA.getId().toString())))
                    .andExpect(jsonPath("$.data.name", is(updateDto.getName())))
                    .andExpect(jsonPath("$.data.email", is(updateDto.getEmail())));
        }

        @Test
        @DisplayName("Should return 200 OK when ADMIN updates any customer data")
        @WithMockUser(roles = "ADMIN")
        void should_Return200_When_AdminUpdatesAnyData() throws Exception {
            String jsonBody = objectMapper.writeValueAsString(updateDto);

            mockMvc.perform(
                            put("/customers/{id}", customerA.getId())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(jsonBody)
                    )
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.success", is(true)))

                    .andExpect(jsonPath("$.data.id", is(customerA.getId().toString())))
                    .andExpect(jsonPath("$.data.name", is(updateDto.getName())))
                    .andExpect(jsonPath("$.data.email", is(updateDto.getEmail())));
        }
    }

    @Nested
    @DisplayName("DELETE /customers/{id} tests")
    class DeleteCustomerTests {

        @Test
        @DisplayName("Should return 401 - Unauthorized when not authenticated")
        void should_ReturnUnauthorized_When_NotAuthenticated() throws Exception {

            mockMvc.perform(delete("/customers/{id}", customerA.getId()))
                    .andExpect(status().isUnauthorized())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.UNAUTHORIZED_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.UNAUTHORIZED_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 403 - Forbidden when customer tries to delete another customer")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnForbidden_When_CustomerDeletesAnotherCustomer() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userB));

            mockMvc.perform(delete("/customers/{id}", customerA.getId()))
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 404 - Not Found when ADMIN deletes non-existent customer")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnResourceNotFound_When_AdminDeletesNonExistentCustomer() throws Exception {
            mockMvc.perform(delete("/customers/{id}", UUID.randomUUID().toString()))
                    .andExpect(status().isNotFound())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.RESOURCE_NOT_FOUND.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage())))
                    .andExpect(jsonPath("$.timestamp", notNullValue()));
        }

        @Test
        @DisplayName("Should return 204 - No Content when customer deletes their own data")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnNoContent_When_CustomerDeletesOwnData() throws Exception {
            when(securityService.getCurrentUser()).thenReturn(Optional.of(userA));

            mockMvc.perform(delete("/customers/{id}", customerA.getId()))
                    .andExpect(status().isNoContent());

            Optional<Customer> deletedCustomer = customerRepository.findById(customerA.getId());
            assertTrue(deletedCustomer.isPresent(), "Customer should still exist (soft delete)");
            assertFalse(deletedCustomer.get().getActive(), "Customer 'active' flag should be false");
        }

        @Test
        @DisplayName("Should return 204 - No Content when ADMIN deletes any customer")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnNoContent_When_AdminDeletesAnyCustomer() throws Exception {
            mockMvc.perform(delete("/customers/{id}", customerA.getId()))
                    .andExpect(status().isNoContent());

            Optional<Customer> deletedCustomer = customerRepository.findById(customerA.getId());
            assertTrue(deletedCustomer.isPresent(), "Customer should still exist (soft delete)");
            assertFalse(deletedCustomer.get().getActive(), "Customer 'active' flag should be false");
        }
    }

    @Nested
    @DisplayName("GET /customers/email/{email} tests")
    class GetCustomerByEmailTests {

        @Test
        @DisplayName("Should return 401 - Unauthorized when not authenticated")
        void should_ReturnUnauthorized_When_NotAuthenticated() throws Exception {

            mockMvc.perform(get("/customers/email/{email}", customerA.getEmail()))
                    .andExpect(status().isUnauthorized())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.UNAUTHORIZED_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.UNAUTHORIZED_ERROR.getDefaultMessage())));
        }


        @Test
        @DisplayName("Should return 403 - Forbidden when authenticated as CUSTOMER")
        @WithMockUser(roles = "CUSTOMER")
        void should_ReturnForbidden_When_RoleIsCustomer() throws Exception {

            mockMvc.perform(get("/customers/email/{email}", customerA.getEmail()))
                    .andExpect(status().isForbidden())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.FORBIDDEN_ACCESS.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.FORBIDDEN_ACCESS.getDefaultMessage())));
        }

        @Test
        @DisplayName("Should return 400 - Bad Request when ADMIN sends an invalid email format")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnBadRequest_When_EmailFormatIsInvalid() throws Exception {
            String invalidEmail = "not-an-email.com";

            mockMvc.perform(get("/customers/email/{email}", invalidEmail))
                    .andExpect(status().isBadRequest())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.VALIDATION_ERROR.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.VALIDATION_ERROR.getDefaultMessage())))
                    .andExpect(jsonPath("$.error.details", containsString("O e-mail deve ser válido")));
        }

        @Test
        @DisplayName("Should return 404 - Not Found when ADMIN requests non-existent email")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnResourceNotFound_When_EmailNotFound() throws Exception {
            String nonExistentEmail = "notfound@email.com";

            mockMvc.perform(get("/customers/email/{email}", nonExistentEmail))
                    .andExpect(status().isNotFound())

                    .andExpect(jsonPath("$.success", is(false)))
                    .andExpect(jsonPath("$.error", notNullValue()))

                    .andExpect(jsonPath("$.error.code", is(ErrorCode.RESOURCE_NOT_FOUND.getCode())))
                    .andExpect(jsonPath("$.error.message", is(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage())))
                    .andExpect(jsonPath("$.error.details", is("Cliente não encontrado")));
        }

        @Test
        @DisplayName("Should return 200 - OK and Customer data when ADMIN requests existing email")
        @WithMockUser(roles = "ADMIN")
        void should_ReturnOk_When_AdminRequestsExistingEmail() throws Exception {
            mockMvc.perform(get("/customers/email/{email}", customerA.getEmail()))
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.success", is(true)))

                    .andExpect(jsonPath("$.data.id", is(customerA.getId().toString())))
                    .andExpect(jsonPath("$.data.name", is(customerA.getName())))
                    .andExpect(jsonPath("$.data.email", is(customerA.getEmail())));
        }
    }
}