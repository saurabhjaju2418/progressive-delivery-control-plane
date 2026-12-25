package dev.saurabh.delivery;

import dev.saurabh.delivery.api.ApiKeyRateLimitFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

/** API-key + rate-limit filter: demo default must stay open. */
class ApiKeyRateLimitFilterTest {

    private int run(ApiKeyRateLimitFilter filter, String method, String path,
                    String apiKeyHeader) throws Exception {
        var request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("203.0.113.7");
        if (apiKeyHeader != null) request.addHeader("X-Api-Key", apiKeyHeader);
        var response = new MockHttpServletResponse();
        AtomicBoolean chained = new AtomicBoolean(false);
        filter.doFilter(request, response, (req, res) -> chained.set(true));
        return chained.get() ? 200 : response.getStatus();
    }

    @Test void demoDefaultNoKeyConfiguredStaysOpen() throws Exception {
        var filter = new ApiKeyRateLimitFilter("", 120);
        assertThat(run(filter, "POST", "/api/v1/anything", null)).isEqualTo(200);
    }

    @Test void configuredKeyRequiredForWritesOnly() throws Exception {
        var filter = new ApiKeyRateLimitFilter("test-key", 120);
        assertThat(run(filter, "POST", "/api/v1/anything", null)).isEqualTo(401);
        assertThat(run(filter, "POST", "/api/v1/anything", "wrong")).isEqualTo(401);
        assertThat(run(filter, "POST", "/api/v1/anything", "test-key")).isEqualTo(200);
        assertThat(run(filter, "GET", "/api/v1/anything", null)).isEqualTo(200);
        assertThat(run(filter, "GET", "/actuator/health", null)).isEqualTo(200);
    }

    @Test void rateLimitReturns429() throws Exception {
        var filter = new ApiKeyRateLimitFilter("", 2);
        assertThat(run(filter, "GET", "/api/v1/anything", null)).isEqualTo(200);
        assertThat(run(filter, "GET", "/api/v1/anything", null)).isEqualTo(200);
        assertThat(run(filter, "GET", "/api/v1/anything", null)).isEqualTo(429);
    }
}
