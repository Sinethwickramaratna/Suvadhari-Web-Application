package com.suvadhari.adminapi.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.suvadhari.adminapi.config.AppProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-IP limit on /api/auth/** (login, registration, password reset), one-minute fixed
 * windows. In-memory: fine for one instance; use a shared store (e.g. Redis) when scaling out.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000;

    private final int limit;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(AppProperties properties, Clock clock) {
        this.limit = properties.rateLimit().authRequestsPerMinute();
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/auth/")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long now = clock.millis();
        long windowStart = now - (now % WINDOW_MILLIS);
        Window window = windows.compute(request.getRemoteAddr(),
                (ip, current) -> current == null || current.start != windowStart ? new Window(windowStart) : current);

        if (window.count.incrementAndGet() > limit) {
            long retryAfterSeconds = Math.max(1, (windowStart + WINDOW_MILLIS - now) / 1000);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(
                    "{\"message\":\"Too many requests from this IP, please try again after a minute.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    @Scheduled(fixedDelay = WINDOW_MILLIS)
    void evictOldWindows() {
        long currentStart = clock.millis() - (clock.millis() % WINDOW_MILLIS);
        windows.values().removeIf(w -> w.start < currentStart);
    }

    private static final class Window {
        final long start;
        final AtomicInteger count = new AtomicInteger();

        Window(long start) {
            this.start = start;
        }
    }
}
