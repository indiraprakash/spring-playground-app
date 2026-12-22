package com.example.webapp.controller;

import com.example.customer.CustomerService;
import com.example.webapp.CustomerEventPublisher;
import com.example.webapp.dto.CreateCustomerRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
@Validated
@Tag(name = "Customers", description = "Customer operations")
@SecurityRequirement(name = "bearerAuth")
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerEventPublisher customerEventPublisher;

    public CustomerController(
            CustomerService customerService,
            CustomerEventPublisher customerEventPublisher
    ) {
        this.customerService = customerService;
        this.customerEventPublisher = customerEventPublisher;
    }

    @GetMapping
    @Operation(summary = "List customers", description = "Requires the customers.read scope")
    public ResponseEntity<List<CustomerService.Customer>> getCustomers() {
        return ResponseEntity.ok(customerService.getCustomers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer information", description = "Requires the customers.read scope")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer information returned", content = @Content(mediaType = "text/plain", schema = @Schema(type = "string"))),
            @ApiResponse(responseCode = "400", description = "Invalid customer ID", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Insufficient scope", content = @Content)
    })
    public ResponseEntity<String> getCustomer(
            @Parameter(description = "Customer ID", required = true)
            @Positive @PathVariable Long id) {
        return ResponseEntity.ok(customerService.getCustomerInfo(id));
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate a customer email", description = "Requires the customers.validate scope")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Whether the email is valid", content = @Content(mediaType = "application/json", schema = @Schema(type = "boolean"))),
            @ApiResponse(responseCode = "400", description = "Invalid email", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Insufficient scope", content = @Content)
    })
    public ResponseEntity<Boolean> validateCustomer(
            @Parameter(description = "Email address to validate", required = true)
            @RequestParam @NotBlank @Email String email) {
        return ResponseEntity.ok(customerService.validateCustomer(email));
    }

    @PostMapping
    @Operation(summary = "Create a customer", description = "Requires the customers.write scope")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer created", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Map.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token", content = @Content),
            @ApiResponse(responseCode = "403", description = "Insufficient scope", content = @Content)
    })
    public ResponseEntity<Map<String, Long>> createCustomer(
            @Valid @RequestBody CreateCustomerRequest request) {
        Long id = customerService.createCustomer(request.name(), request.email());
        customerEventPublisher.publishCustomerChanged();
        return ResponseEntity.ok(Map.of("id", id));
    }
}
