package com.deliverytech.delivery_api.service.impl;

import com.deliverytech.delivery_api.dto.request.CustomerRequestDto;
import com.deliverytech.delivery_api.dto.response.CustomerResponseDto;
import com.deliverytech.delivery_api.exceptions.ConflictException;
import com.deliverytech.delivery_api.exceptions.ResourceNotFoundException;
import com.deliverytech.delivery_api.mapper.CustomerMapper;
import com.deliverytech.delivery_api.model.Customer;
import com.deliverytech.delivery_api.repository.CustomerRepository;
import com.deliverytech.delivery_api.security.SecurityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper mapper;

    @Mock
    private SecurityService securityService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @Nested
    @DisplayName("create() tests")
    class CustomerCreateTests {
        @Test
        @DisplayName("Should throw conflict exception when email already exists")
        void should_ThrowConflictException_When_EmailAlreadyExists() {
            CustomerRequestDto requestDto = new CustomerRequestDto();
            requestDto.setEmail("duplicatedEmail@email.com");
            requestDto.setName("Customer name");

            when(customerRepository.existsByEmail("duplicatedEmail@email.com")).thenReturn(true);

            ConflictException exception = assertThrows(ConflictException.class, () -> {
                customerService.create(requestDto);
            });

            assertEquals("E-mail já está em uso", exception.getMessage());
            verify(customerRepository).existsByEmail("duplicatedEmail@email.com");
            verify(customerRepository, never()).save(any(Customer.class));
        }

        @Test
        @DisplayName("Should create customer with success when data is valid")
        void should_CreateCustomer_When_DataIsValid() {
            CustomerRequestDto requestDto = new CustomerRequestDto();
            requestDto.setEmail("customer@email.com");
            requestDto.setName("Customer");
            requestDto.setAddress("Rua A, 1000");
            requestDto.setPhoneNumber("11922334455");

            Customer customerToSave = new Customer();
            customerToSave.setEmail("customer@email.com");
            customerToSave.setName("Customer");

            Customer savedCustomer = new Customer();
            savedCustomer.setId(UUID.randomUUID());
            savedCustomer.setName(customerToSave.getName());
            savedCustomer.setEmail(customerToSave.getEmail());
            savedCustomer.setActive(true);

            CustomerResponseDto expectedResponse = new CustomerResponseDto(
                    savedCustomer.getId(),
                    savedCustomer.getName(),
                    savedCustomer.getEmail(),
                    null,
                    null,
                    savedCustomer.getActive()
            );

            when(customerRepository.existsByEmail(requestDto.getEmail())).thenReturn(false);
            when(mapper.toEntity(requestDto)).thenReturn(customerToSave);
            when(customerRepository.save(any(Customer.class))).thenReturn(savedCustomer);
            when(mapper.toDto(savedCustomer)).thenReturn(expectedResponse);

            CustomerResponseDto createResponse = customerService.create(requestDto);

            assertNotNull(createResponse);

            assertEquals(expectedResponse.id(), createResponse.id());
            assertEquals(expectedResponse.email(), createResponse.email());
            assertEquals(expectedResponse.active(), createResponse.active());

            verify(customerRepository).existsByEmail("customer@email.com");
            verify(mapper).toEntity(requestDto);
            verify(customerRepository).save(customerToSave);
            verify(mapper).toDto(savedCustomer);
        }
    }

    @Nested
    @DisplayName("findById() and findByIdResponse() tests")
    class CustomerFindByIdTests {
        @Test
        @DisplayName("Should throw NotFound exception when id not exists")
        void shouldThrowResourceNotFoundExceptionWhenIdNotExists() {
            var uuid = UUID.randomUUID();

            when(customerRepository.findById(uuid)).thenReturn(Optional.empty());

            ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
                customerService.findById(uuid);
            });

            assertEquals("Cliente não encontrado", exception.getMessage());
            verify(customerRepository).findById(uuid);
            verify(mapper, never()).toDto(any(Customer.class));
        }

        @Test
        @DisplayName("Should return a CustomerResponseDto when id exists")
        void shouldReturnCustomerResponseDtoWhenIdExists() {
            final UUID uuid = UUID.randomUUID();

            Customer customerFound = new Customer();
            customerFound.setId(uuid);
            customerFound.setName("Customer");
            customerFound.setEmail("customer@email.com");
            customerFound.setActive(true);

            CustomerResponseDto responseDto = new CustomerResponseDto(
                    uuid,
                    customerFound.getName(),
                    customerFound.getEmail(),
                    null,
                    null,
                    customerFound.getActive()
            );

            when(customerRepository.findById(uuid)).thenReturn(Optional.of(customerFound));
            when(mapper.toDto(customerFound)).thenReturn(responseDto);

            CustomerResponseDto expectedResult = customerService.findByIdResponse(uuid.toString());

            assertNotNull(expectedResult);
            assertEquals(responseDto.id(), expectedResult.id());
            assertEquals(responseDto.name(), expectedResult.name());

            verify(customerRepository).findById(uuid);
            verify(mapper).toDto(customerFound);
        }
    }

    @Nested
    @DisplayName("findAllActive() tests")
    class findAllActiveTests {
        @Test
        @DisplayName("Should return all active customers with pagination when data exists")
        void should_ReturnAllActiveCustomers_When_DataExists() {
            Pageable pageable = PageRequest.of(0, 10);

            Customer c1 = new Customer();
            c1.setId(UUID.randomUUID());
            c1.setName("Customer 1");

            Customer c2 = new Customer();
            c2.setId(UUID.randomUUID());
            c2.setName("Customer 2");

            List<Customer> customersList = List.of(c1, c2);
            Page<Customer> customersPageMock = new PageImpl<>(customersList, pageable, customersList.size());

            var dtoC1 = new CustomerResponseDto(c1.getId(), c1.getName(), null, null, null, true);
            var dtoC2 = new CustomerResponseDto(c2.getId(), c2.getName(), null, null, null, true);

            when(customerRepository.findByActiveTrue(pageable)).thenReturn(customersPageMock);
            when(mapper.toDto(c1)).thenReturn(dtoC1);
            when(mapper.toDto(c2)).thenReturn(dtoC2);

            Page<CustomerResponseDto> result = customerService.findAllActive(pageable);

            assertNotNull(result);

            assertEquals(2, result.getTotalElements());
            assertEquals(1, result.getTotalPages());

            assertEquals(2, result.getContent().size());
            assertEquals("Customer 1", result.getContent().get(0).name());
            assertEquals("Customer 2", result.getContent().get(1).name());

            verify(customerRepository).findByActiveTrue(pageable);
            verify(mapper).toDto(c1);
            verify(mapper).toDto(c2);
            verify(mapper, times(2)).toDto(any(Customer.class));
        }

        @Test
        @DisplayName("Should return an empty page when no data exists")
        void should_ReturnEmptyPage_When_NoDataExists() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Customer> customersPageMock = Page.empty(pageable);

            when(customerRepository.findByActiveTrue(pageable)).thenReturn(customersPageMock);

            Page<CustomerResponseDto> result = customerService.findAllActive(pageable);

            assertNotNull(result);

            assertTrue(result.isEmpty());
            assertEquals(0, result.getTotalElements());

            verify(customerRepository).findByActiveTrue(pageable);
            verify(mapper, never()).toDto(any(Customer.class));
        }
    }

    @Nested
    @DisplayName("updateCustomer() tests")
    class UpdateCustomerTests {
        private UUID customerId;
        private Customer existingCustomer;
        private CustomerRequestDto updateRequest;

        @BeforeEach
        void setup() {
            customerId = UUID.randomUUID();

            updateRequest = new CustomerRequestDto();
            updateRequest.setName("Update Customer");
            updateRequest.setEmail("new@email.com");
            updateRequest.setAddress("Rua A, 2000");
            updateRequest.setPhoneNumber("(11) 92233-4455");

            existingCustomer = new Customer();
            existingCustomer.setId(customerId);
            existingCustomer.setName("Customer");
            existingCustomer.setEmail("actual@email.com");
            existingCustomer.setAddress("Rua A, 1000");
            existingCustomer.setPhoneNumber("11966778899");
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when customer not exists")
        void shouldThrowResourceNotFoundExceptionWhenCustomerNotExists() {
            when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

            var exception = assertThrows(ResourceNotFoundException.class, () -> {
                customerService.updateCustomer(customerId.toString(), updateRequest);
            });

            assertEquals("Cliente não encontrado", exception.getMessage());

            verify(customerRepository).findById(customerId);
            verify(customerRepository, never()).existsByEmail(anyString());
            verify(customerRepository, never()).save(any(Customer.class));
        }

        @Test
        @DisplayName("Should throw ConflictException when new email already exists")
        void shouldThrowConflictExceptionWhenNewEmailAlreadyExists() {
            when(customerRepository.findById(customerId)).thenReturn(Optional.of(existingCustomer));
            when(customerRepository.existsByEmail("new@email.com")).thenReturn(true);

            var exception = assertThrows(ConflictException.class, () -> {
                customerService.updateCustomer(customerId.toString(), updateRequest);
            });

            assertEquals("E-mail já está em uso", exception.getMessage());

            verify(customerRepository).findById(customerId);
            verify(customerRepository).existsByEmail("new@email.com");
            verify(customerRepository, never()).save(any(Customer.class));
        }

        @Test
        @DisplayName("Should update customer when data is valid")
        void shouldUpdateCustomerWhenDataIsValid() {
            when(customerRepository.findById(customerId)).thenReturn(Optional.of(existingCustomer));
            when(customerRepository.existsByEmail("new@email.com")).thenReturn(false);

            when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
                return invocation.getArgument(0);
            });

            when(mapper.toDto(any(Customer.class))).thenAnswer(invocation -> {
                Customer updatedCustomer = invocation.getArgument(0);
                return new CustomerResponseDto(
                        updatedCustomer.getId(),
                        updatedCustomer.getName(),
                        updatedCustomer.getEmail(),
                        updatedCustomer.getPhoneNumber(),
                        updatedCustomer.getAddress(),
                        updatedCustomer.getActive()
                );
            });

            CustomerResponseDto expectedResponse = customerService.updateCustomer(customerId.toString(), updateRequest);

            assertNotNull(expectedResponse);

            assertEquals(updateRequest.getName(), expectedResponse.name());
            assertEquals(updateRequest.getEmail(), expectedResponse.email());
            assertEquals(updateRequest.getAddress(), expectedResponse.address());
            assertEquals("11922334455", expectedResponse.phoneNumber());

            verify(customerRepository).findById(customerId);
            verify(customerRepository).existsByEmail(updateRequest.getEmail());
            verify(customerRepository).save(any(Customer.class));
            verify(mapper).toDto(any(Customer.class));
        }

        @Test
        @DisplayName("Should update customer without email check when email is unchanged")
        void shouldUpdateCustomerWhenEmailIsUnchanged() {
            updateRequest.setEmail("actual@email.com");

            when(customerRepository.findById(customerId)).thenReturn(Optional.of(existingCustomer));

            when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
                return invocation.getArgument(0);
            });

            when(mapper.toDto(any(Customer.class))).thenAnswer(invocation -> {
                Customer updatedCustomer = invocation.getArgument(0);
                return new CustomerResponseDto(
                        updatedCustomer.getId(),
                        updatedCustomer.getName(),
                        updatedCustomer.getEmail(),
                        updatedCustomer.getPhoneNumber(),
                        updatedCustomer.getAddress(),
                        updatedCustomer.getActive()
                );
            });

            CustomerResponseDto expectedResponse = customerService.updateCustomer(customerId.toString(), updateRequest);

            assertNotNull(expectedResponse);

            assertEquals(updateRequest.getName(), expectedResponse.name());
            assertEquals(updateRequest.getEmail(), expectedResponse.email());

            verify(customerRepository).findById(customerId);
            verify(customerRepository, never()).existsByEmail(anyString());
            verify(customerRepository).save(any(Customer.class));
            verify(mapper).toDto(any(Customer.class));
        }
    }

    @Nested
    @DisplayName("findByEmail() tests")
    class FindByEmailTests {

        private String testEmail;

        @BeforeEach
        void setUp() {
            testEmail = "test@email.com";
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when email is not found")
        void should_ThrowResourceNotFound_When_EmailNotFound() {
            when(customerRepository.findByEmail(testEmail)).thenReturn(Optional.empty());

            ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
                customerService.findByEmail(testEmail);
            });

            assertEquals("Cliente não encontrado", exception.getMessage());

            verify(customerRepository).findByEmail(testEmail);
            verify(mapper, never()).toDto(any(Customer.class));
        }

        @Test
        @DisplayName("Should return CustomerResponseDto when email exists")
        void should_ReturnCustomerDto_When_EmailExists() {
            Customer foundCustomer = new Customer();
            foundCustomer.setId(UUID.randomUUID());
            foundCustomer.setEmail(testEmail);
            foundCustomer.setName("Test User");

            CustomerResponseDto expectedDto = new CustomerResponseDto(
                    foundCustomer.getId(),
                    foundCustomer.getName(),
                    foundCustomer.getEmail(),
                    null,
                    null,
                    null
            );

            when(customerRepository.findByEmail(testEmail)).thenReturn(Optional.of(foundCustomer));
            when(mapper.toDto(foundCustomer)).thenReturn(expectedDto);

            CustomerResponseDto actualDto = customerService.findByEmail(testEmail);

            assertNotNull(actualDto);
            assertEquals(expectedDto, actualDto);
            assertEquals(testEmail, actualDto.email());

            verify(customerRepository).findByEmail(testEmail);
            verify(mapper).toDto(foundCustomer);
        }
    }
}
