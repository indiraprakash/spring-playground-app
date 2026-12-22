package com.example.webapp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.webapp.CustomerEventPublisher;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@SpringBootTest
@ActiveProfiles("test")
class CustomerSecurityTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private CustomerEventPublisher customerEventPublisher;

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
                        .with(csrf())
                        .param("email", "alice@example.com"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void redirectsUnauthenticatedBrowserRequestsToOidcLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string(
                        "Location",
                        containsString("/oauth2/authorization/oidc")
                ));
    }

    @Test
    void reportsSessionStatusWithoutExposingAuthenticationDetails() throws Exception {
        mockMvc.perform(get("/api/auth/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));

        mockMvc.perform(get("/api/auth/session")
                        .with(oauth2Login().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    void documentsBearerAuthenticationAndCustomerReadScopeInOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs").with(oauth2Login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type")
                        .value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme")
                        .value("bearer"))
                .andExpect(jsonPath("$.paths['/api/customers'].get.description")
                        .value("Requires the customers.read scope"));
    }

    @Test
    void createsCsrfCookieForBrowserSessionRequests() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void startsOidcAuthorizationCodeLogin() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/oidc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string(
                        "Location",
                        containsString("http://issuer.test/oauth2/authorize")
                ))
                .andExpect(header().string("Location", containsString("response_type=code")))
                .andExpect(header().string(
                        "Location",
                        containsString("scope=openid%20customers.read")
                ))
                .andExpect(header().string("Location", not(containsString("profile"))));
    }

    @Test
    void requiresCsrfForBrowserLogout() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/logout").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void allowsOidcSessionWithReadScopeToListCustomers() throws Exception {
        mockMvc.perform(get("/api/customers")
                        .with(oauth2Login().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void protectsCustomerEventStreamWithReadScope() throws Exception {
        mockMvc.perform(get("/api/customers/events"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/customers/events")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.write")
                        )))
                .andExpect(status().isForbidden());

        Mockito.when(customerEventPublisher.subscribe()).thenReturn(new SseEmitter(100L));
        mockMvc.perform(get("/api/customers/events")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers
                                .request().asyncStarted()
                );

        Mockito.verify(customerEventPublisher).subscribe();
    }

    @Test
    void sessionAuthenticationRequiresCsrfForWrites() throws Exception {
        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(oauth2Login().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.validate")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(oauth2Login().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.validate")
                        ))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    @Test
    void acceptsAngularCookieCsrfHeaderForSessionCustomerCreation() throws Exception {
        String csrfToken = "test-csrf-token";

        mockMvc.perform(post("/api/customers")
                        .cookie(new Cookie("XSRF-TOKEN", csrfToken))
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Session Customer\",\"email\":\"session@example.com\"}")
                        .with(oauth2Login().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.write")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());
        Mockito.verify(customerEventPublisher).publishCustomerChanged();
    }

    @Test
    void bearerClientsDoNotNeedCsrfTokens() throws Exception {
        Jwt bearer = Jwt.withTokenValue("write-token")
                .header("alg", "none")
                .claim("scope", "customers.validate")
                .build();
        when(jwtDecoder.decode("write-token")).thenReturn(bearer);

        mockMvc.perform(post("/api/customers/validate")
                        .header("Authorization", "Bearer write-token")
                        .param("email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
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
                        .with(csrf())
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(csrf())
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.write")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com")
                        .with(csrf())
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
                        .with(csrf())
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test User\",\"email\":\"test@example.com\"}")
                        .with(csrf())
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
                            .with(csrf())
                            .with(jwt().authorities(
                                    new SimpleGrantedAuthority("SCOPE_customers.write")
                            )))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void deniesUnmatchedApiRoutesEvenWithCustomerScopes() throws Exception {
        mockMvc.perform(get("/api/admin")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read"),
                                new SimpleGrantedAuthority("SCOPE_customers.validate"),
                                new SimpleGrantedAuthority("SCOPE_customers.write")
                        )))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/session")
                        .with(csrf())
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("SCOPE_customers.read")
                        )))
                .andExpect(status().isForbidden());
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
