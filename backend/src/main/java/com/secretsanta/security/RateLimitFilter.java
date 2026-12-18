package com.secretsanta.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;


public class RateLimitFilter extends OncePerRequestFilter {
    private final int perMinute;
    private final ConcurrentHashMap<String, long[]> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(int perMinute) { this.perMinute = perMinute; }

    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) { chain.doFilter(req, res); return; }
        long minute = System.currentTimeMillis() / 60_000;
        long[] w = windows.compute(auth.getName(), (k, old) -> old == null || old[0] != minute ? new long[]{minute, 1} : new long[]{minute, old[1] + 1});
        if (windows.size() > 10_000) windows.entrySet().removeIf(e -> e.getValue()[0] != minute);
        if (w[1] > perMinute) {
            res.setStatus(429);
            res.setHeader("Retry-After", "60");
            res.setContentType("application/json");
            res.getWriter().write("{\"message\":\"Too many requests. Slow down a little.\"}");
            return;
        }
        chain.doFilter(req, res);
    }
}
