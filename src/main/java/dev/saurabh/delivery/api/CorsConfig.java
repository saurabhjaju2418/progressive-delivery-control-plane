package dev.saurabh.delivery.api;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.config.annotation.*;
@Configuration
public class CorsConfig implements WebMvcConfigurer {
  @Value("${app.cors-origins:http://localhost:*,https://*.pages.dev}")
  private String origins;
  @Override public void addCorsMappings(CorsRegistry r){
    r.addMapping("/api/**").allowedOriginPatterns(origins.split(","))
     .allowedMethods("GET","POST").allowedHeaders("*").maxAge(3600);
  }
}
