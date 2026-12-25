package dev.saurabh.delivery.api;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Production hardening, demo-safe by design (plain English):
 *
 * 1. API key (optional): if the API_KEY environment variable is set, every
 *    write (POST/PUT/PATCH/DELETE) under /api/ must send a matching
 *    X-Api-Key header, otherwise HTTP 401. If API_KEY is not set — the
 *    public demo default — nothing changes and no key is needed.
 *    Reads stay open either way, so the demo console keeps working.
 *    The X-Role header still applies on top of this.
 * 2. Rate limit: each client IP may make at most RATE_LIMIT_PER_MINUTE
 *    requests per minute to /api/ (default 120, 0 disables). Over the cap
 *    the answer is HTTP 429 with a plain-English fix hint and Retry-After.
 *    In-memory fixed window: right size for one instance; a multi-instance
 *    deployment would move this counter to Redis/a gateway.
 */
public class ApiKeyRateLimitFilter implements Filter {
    private static final Set<String> WRITES = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final String apiKey;
    private final int limitPerMinute;
    private final ConcurrentHashMap<String, long[]> windows = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> counts = new ConcurrentHashMap<>();

    public ApiKeyRateLimitFilter(String apiKey, int limitPerMinute) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.limitPerMinute = limitPerMinute;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/") || "OPTIONS".equals(request.getMethod())) {
            chain.doFilter(req, res);
            return;
        }
        if (!apiKey.isEmpty() && WRITES.contains(request.getMethod())) {
            String sent = request.getHeader("X-Api-Key");
            boolean ok = sent != null && MessageDigest.isEqual(
                    apiKey.getBytes(StandardCharsets.UTF_8),
                    sent.trim().getBytes(StandardCharsets.UTF_8));
            if (!ok) {
                reject(response, 401, "API_KEY_REQUIRED",
                        "This server needs an API key for changes.",
                        "Send header X-Api-Key with the key configured on the server (API_KEY). Viewing still works without it.");
                return;
            }
        }
        if (limitPerMinute > 0 && !allow(clientIp(request))) {
            response.setHeader("Retry-After", "60");
            reject(response, 429, "RATE_LIMITED",
                    "Too many requests from your address in one minute.",
                    "Wait about a minute, then try again. Nothing was changed by the blocked request.");
            return;
        }
        chain.doFilter(req, res);
    }

    private boolean allow(String ip) {
        long minute = System.currentTimeMillis() / 60_000L;
        long[] window = windows.computeIfAbsent(ip, k -> new long[]{minute});
        synchronized (window) {
            if (window[0] != minute) {
                window[0] = minute;
                counts.put(ip, new AtomicInteger(0));
            }
        }
        if (windows.size() > 10_000) { // opportunistic cleanup, bounded memory
            windows.entrySet().removeIf(e -> e.getValue()[0] != minute);
            counts.keySet().retainAll(windows.keySet());
        }
        return counts.computeIfAbsent(ip, k -> new AtomicInteger(0))
                .incrementAndGet() <= limitPerMinute;
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank())
            return forwarded.split(",")[0].trim();
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private static void reject(HttpServletResponse response, int status,
                               String code, String message, String fix) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message
                + "\",\"fix\":\"" + fix + "\"}");
    }
}
