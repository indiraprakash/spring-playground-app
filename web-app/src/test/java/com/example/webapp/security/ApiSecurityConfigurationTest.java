package com.example.webapp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class ApiSecurityConfigurationTest {

    private final JwtDecoder decoder = new ApiSecurityConfiguration().mockJwtDecoder("test-api");

    @Test
    void developmentDecoderRequiresExplicitScopes() {
        assertThatThrownBy(() -> decoder.decode("dev-token"))
                .isInstanceOf(BadJwtException.class)
                .hasMessageContaining("explicitly declare scopes");
        assertThatThrownBy(() -> decoder.decode("scopes-"))
                .isInstanceOf(BadJwtException.class)
                .hasMessageContaining("at least one scope");
    }

    @Test
    void developmentDecoderGrantsOnlyExplicitlyRequestedScopes() {
        Jwt jwt = decoder.decode("scopes-customers.read+customers.write");

        assertThat(jwt.getClaimAsString("scope"))
                .isEqualTo("customers.read customers.write");
        assertThat(jwt.getAudience()).containsExactly("test-api");
    }
}
