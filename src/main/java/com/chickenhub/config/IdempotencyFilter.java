package com.chickenhub.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight Idempotency-Key guard preventing duplicate execution of retried POST commands (NFR-IDEM-001).
 */
@Component
public class IdempotencyFilter extends OncePerRequestFilter {

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private final Set<String> processedKeys = ConcurrentHashMap.newKeySet();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String key = request.getHeader(IDEMPOTENCY_KEY_HEADER);
        if ("POST".equalsIgnoreCase(request.getMethod()) && key != null && !key.isBlank()) {
            String scopedKey = request.getRequestURI() + "::" + key.trim();
            if (!processedKeys.add(scopedKey)) {
                response.setStatus(HttpServletResponse.SC_CONFLICT);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"success\":false,\"message\":\"Yêu cầu trùng lặp (Idempotency-Key đã được xử lý)\",\"data\":null}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
