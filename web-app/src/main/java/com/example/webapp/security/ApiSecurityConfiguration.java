package com.example.webapp.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration(proxyBeanMethods = false)
public class ApiSecurityConfiguration {

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            CsrfTokenRepository csrfTokenRepository
    ) throws Exception {
        return http
                .securityMatcher("/api/**")
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                        .ignoringRequestMatchers(ApiSecurityConfiguration::hasBearerToken)
                )
                .sessionManagement(session -> session.sessionCreationPolicy(
                        SessionCreationPolicy.IF_REQUIRED
                ))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/session",
                                "/api/auth/csrf"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/customers/**")
                        .hasAuthority("SCOPE_customers.read")
                        .requestMatchers(HttpMethod.POST, "/api/customers/validate")
                        .hasAuthority("SCOPE_customers.validate")
                        .requestMatchers(HttpMethod.POST, "/api/customers")
                        .hasAuthority("SCOPE_customers.write")
                        // No other customer methods/routes are implemented yet.
                        .requestMatchers("/api/customers/**").denyAll()
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(
                        Customizer.withDefaults()
                ))
                .build();
    }

    @Bean
    CookieCsrfTokenRepository csrfTokenRepository(
            @Value("${app.security.csrf-cookie-secure:false}") boolean secure
    ) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.sameSite("Lax").secure(secure));
        return repository;
    }

    private static boolean hasBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        return authorization != null && authorization.startsWith("Bearer ");
    }

    @Bean
    OAuth2TokenValidator<Jwt> apiAudienceValidator(
            @Value("${app.security.audience}") String audience
    ) {
        return jwt -> jwt.getAudience() != null && jwt.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        OAuth2ErrorCodes.INVALID_TOKEN,
                        "Token is not intended for this API",
                        null
                ));
    }

    @Bean
    @Profile("!dev")
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            OAuth2TokenValidator<Jwt> apiAudienceValidator
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuerUri),
                apiAudienceValidator
        ));
        return decoder;
    }

    @Bean
    @Profile("dev & !prod")
    JwtDecoder mockJwtDecoder(
            @Value("${app.security.audience}") String audience
    ) {
        return token -> {
            if (token == null || !token.startsWith("scopes-")) {
                throw new BadJwtException(
                        "A development token must explicitly declare scopes"
                );
            }

            String scopes = Arrays.stream(
                            token.substring("scopes-".length()).split("\\+")
                    )
                    .filter(scope -> !scope.isBlank())
                    .collect(Collectors.joining(" "));
            if (scopes.isBlank()) {
                throw new BadJwtException(
                        "A development token must declare at least one scope"
                );
            }

            Instant now = Instant.now();
            return Jwt.withTokenValue(token)
                    .header("alg", "none")
                    .subject("dev-user")
                    .issuer("mock://local-dev")
                    .audience(List.of(audience))
                    .claim("scope", scopes)
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(3600))
                    .build();
        };
    }
}
