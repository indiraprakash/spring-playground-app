package com.example.webapp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import org.springframework.http.HttpMethod;

@SpringBootTest
@ActiveProfiles("test")
class CustomerSecurityTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    @Qualifier("apiAudienceValidator")
    private OAuth2TokenValidator<Jwt> apiAudienceValidator;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    void rejectsRequestsWithoutBearerAuthentication() throws Exception {
        mockMvc.perform(get("/api/customers/42"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresReadScopeForCustomerLookup() throws Exception {
        mockMvc.perform(get("/api/customers/42")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.validate")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/customers/42")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isOk())
                .andExpect(content().string("Customer ID: 42"));
    }

    @Test
    void requiresReadScopeForCustomerList() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/customers")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.validate")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/customers")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void requiresValidationScopeForEmailValidation() throws Exception {
        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.write")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.validate")
                        )))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    @Test
    void requiresWriteScopeForCustomerCreation() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test User\",\"email\":\"test@example.com\"}")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test User\",\"email\":\"test@example.com\"}")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.write")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    void deniesUnimplementedCustomerMethodsEvenWithWriteScope() throws Exception {
        for (HttpMethod method : List.of(HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE)) {
            mockMvc.perform(request(method, "/api/customers/42")
                            .with(jwt().authorities(
                                    new SimpleGrantedAuthority("SCOPE_customers.write")
                            )))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void requiresTheConfiguredAudienceAndRejectsMissingAudienceCleanly() {
        Jwt wrongAudience = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("aud", List.of("another-api"))
                .build();
        Jwt expectedAudience = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("aud", List.of("spring-playground-api"))
                .build();
        Jwt missingAudience = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("test-user")
                .build();

        assertThat(apiAudienceValidator.validate(wrongAudience).getErrors())
                .anySatisfy(error -> assertThat(error.getErrorCode())
                        .isEqualTo(OAuth2ErrorCodes.INVALID_TOKEN));
        assertThat(apiAudienceValidator.validate(expectedAudience).hasErrors()).isFalse();
        assertThat(apiAudienceValidator.validate(missingAudience).getErrors())
                .anySatisfy(error -> assertThat(error.getErrorCode())
                        .isEqualTo(OAuth2ErrorCodes.INVALID_TOKEN));
    }
}
