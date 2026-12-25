package dev.saurabh.delivery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.net.URI;

@SpringBootApplication
public class DeliveryApplication {
    public static void main(String[] args) {
        // Render/Heroku-style DATABASE_URL is postgres://user:pass@host:port/db;
        // Spring/JDBC needs jdbc:postgresql://host:port/db + separate credentials.
        String url = System.getenv("DATABASE_URL");
        if (url != null && (url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
            URI uri = URI.create(url);
            int port = uri.getPort() == -1 ? 5432 : uri.getPort();
            System.setProperty("spring.datasource.url",
                "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath());
            if (uri.getUserInfo() != null) {
                String[] parts = uri.getUserInfo().split(":", 2);
                System.setProperty("spring.datasource.username", parts[0]);
                if (parts.length > 1) System.setProperty("spring.datasource.password", parts[1]);
            }
        }
        SpringApplication.run(DeliveryApplication.class, args);
    }
}
