package com.example.incrementalExportSystem.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Validates the X-API-Key header on all non-health requests.
 * Set the app.api-key property (or APP_API_KEY env var) to enable enforcement.
 * When the property is empty (default in tests/dev), the filter is a no-op.
 */
@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    @Value("${app.api-key:}")
    private String configuredApiKey;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        // Skip enforcement when no key is configured (dev / test mode)
        if (configuredApiKey == null || configuredApiKey.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Always allow the health-check endpoint
        if ("/health".equals(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        String providedKey = request.getHeader("X-API-Key");
        if (!configuredApiKey.equals(providedKey)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Unauthorized: invalid or missing API key\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
