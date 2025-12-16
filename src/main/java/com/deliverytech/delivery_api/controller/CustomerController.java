package com.deliverytech.delivery_api.controller;

import com.deliverytech.delivery_api.dto.request.CustomerRequestDto;
import com.deliverytech.delivery_api.dto.response.CustomerResponseDto;
import com.deliverytech.delivery_api.dto.response.OrderSummaryResponseDto;
import com.deliverytech.delivery_api.dto.response.errors.ErrorResponse;
import com.deliverytech.delivery_api.dto.response.wrappers.ApiResponseWrapper;
import com.deliverytech.delivery_api.dto.response.wrappers.PagedResponseWrapper;
import com.deliverytech.delivery_api.mapper.CustomerMapper;
import com.deliverytech.delivery_api.service.CustomerService;
import com.deliverytech.delivery_api.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/customers")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Clientes", description = "Endpoints para gerenciamento de clientes")
public class CustomerController {

    private final CustomerService customerService;
    private final OrderService orderService;
    private final CustomerMapper mapper;

    @Operation(summary = "Cria um novo cliente", description = "Cadastra um novo cliente no sistema. O E-mail deve ser único")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Cliente criado com sucesso"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Erro de validação (ex: formato de e-mail inválido ou dados faltando)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "E-mail já cadastrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseWrapper<CustomerResponseDto>> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CustomerRequestDto.class)
                    )
            )
            @Valid @RequestBody CustomerRequestDto dto
    ) {
        CustomerResponseDto customerCreated = customerService.create(dto);
        var response = ApiResponseWrapper.of(customerCreated, "Cliente criado com sucesso");
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(customerCreated.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Busca um cliente por ID", description = "Retorna os dados de um cliente específico baseado no seu UUID")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Cliente encontrado"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cliente não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @customerServiceImpl.isOwnerByEmail(#id)")
    public ResponseEntity<ApiResponseWrapper<CustomerResponseDto>> findById(
            @Parameter(description = "UUID do cliente a ser buscado", required = true)
            @PathVariable String id
    ) {

        CustomerResponseDto customerFound = customerService.findByIdResponse(id);
        var response = ApiResponseWrapper.of(customerFound);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Lista todos os clientes ativos", description = "Retorna uma lista com os dados dos clientes ativos encontrados")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de clientes encontrados"
            )
    })
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagedResponseWrapper<CustomerResponseDto>> findAllActive(
            @ParameterObject Pageable pageable
    ) {
        Page<CustomerResponseDto> customersPage = customerService.findAllActive(pageable);
        var customersResponse = PagedResponseWrapper.of(customersPage);

        return ResponseEntity.ok(customersResponse);
    }

    @Operation(summary = "Busca um cliente por e-mail", description = "Retorna os dados de um cliente específico baseado no e-mail")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Cliente encontrado"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cliente não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
    })
    @GetMapping("/email/{email}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponseWrapper<CustomerResponseDto>> findCustomerByEmail(
            @Parameter(description = "E-mail do cliente a ser buscado", required = true)
            @PathVariable @Email(message = "O e-mail deve ser válido") String email) {
        CustomerResponseDto customerFound = customerService.findByEmail(email);
        var response = ApiResponseWrapper.of(customerFound);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Lista pedidos de um cliente pelo ID",
            description = "Retorna uma lista com os dados dos pedidos finalizados do cliente, a partir do seu UUID")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de pedidos encontrados"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cliente não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{customerId}/orders")
    @PreAuthorize("hasRole('ADMIN') or @customerServiceImpl.isOwnerByEmail(#customerId)")
    public ResponseEntity<PagedResponseWrapper<OrderSummaryResponseDto>> findOrdersByCustomerId(
            @Parameter(description = "ID do cliente", required = true)
            @PathVariable String customerId,

            @ParameterObject Pageable pageable
    ) {
        var orders = orderService.findByCustomerId(customerId, pageable);
        var response = PagedResponseWrapper.of(orders);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Atualiza dados de um cliente por ID", description = "Retorna os dados atualizados do cliente")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Dados atualizados"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cliente não encontrado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Erro de validação (ex: formato de e-mail inválido ou dados faltando)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "E-mail já cadastrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @customerServiceImpl.isOwnerByEmail(#id)")
    public ResponseEntity<ApiResponseWrapper<CustomerResponseDto>> updateCustomer(
            @Parameter(description = "ID do cliente a ser atualizado", required = true)
            @PathVariable String id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CustomerRequestDto.class)
                    )
            )
            @Valid @RequestBody CustomerRequestDto dto
    ) {
        CustomerResponseDto updatedCustomer = customerService.updateCustomer(id, dto);
        var response = ApiResponseWrapper.of(updatedCustomer, "Dados atualizados com sucesso");
        return ResponseEntity.ok(response);

    }

    @Operation(summary = "Desativa um cliente por ID", description = "Desativa um cliente com base no UUID")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Cliente desativado com sucesso"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cliente não encontrado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))
            ),
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @customerServiceImpl.isOwnerByEmail(#id)")
    public ResponseEntity<Void> softDeleteCustomer(
            @Parameter(description = "ID do ciente a ser desativado", required = true)
            @PathVariable String id
    ) {
        customerService.softDeleteCustomer(id);
        return ResponseEntity.noContent().build();
    }
}
