package dev.saurabh.delivery.api;
import jakarta.servlet.Filter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.config.annotation.*;
@Configuration
public class CorsConfig implements WebMvcConfigurer {
  @Value("${app.cors-origins:http://localhost:*,https://*.pages.dev}")
  private String origins;
  @Override public void addCorsMappings(CorsRegistry r){
    r.addMapping("/api/**").allowedOriginPatterns(origins.split(","))
     .allowedMethods("GET","POST").allowedHeaders("Content-Type","X-Role","X-Api-Key").maxAge(3600);
  }
  /** Optional API-key auth for writes + per-IP rate limit (429).
      API_KEY unset (demo default) = no key needed, nothing breaks. */
  @Bean Filter apiKeyRateLimitFilter(
      @Value("${app.api-key:}") String apiKey,
      @Value("${app.rate-limit-per-minute:120}") int rateLimitPerMinute){
    return new ApiKeyRateLimitFilter(apiKey, rateLimitPerMinute);
  }
}
