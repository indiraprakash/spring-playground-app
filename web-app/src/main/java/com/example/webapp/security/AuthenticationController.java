package com.example.webapp.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
class AuthenticationController {

    private final CsrfTokenRepository csrfTokenRepository;

    AuthenticationController(CsrfTokenRepository csrfTokenRepository) {
        this.csrfTokenRepository = csrfTokenRepository;
    }

    @GetMapping("/api/auth/session")
    SessionStatus sessionStatus(Authentication authentication) {
        boolean authenticated = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        return new SessionStatus(authenticated);
    }

    @GetMapping("/api/auth/csrf")
    void csrfToken(HttpServletRequest request, HttpServletResponse response) {
        if (csrfTokenRepository.loadToken(request) == null) {
            csrfTokenRepository.saveToken(
                    csrfTokenRepository.generateToken(request),
                    request,
                    response
            );
        }
    }

    record SessionStatus(boolean authenticated) {
    }
}
