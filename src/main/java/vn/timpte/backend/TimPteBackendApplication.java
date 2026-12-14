package vn.timpte.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * TIM PTE Academy API. Every endpoint lives under the context path {@code /api}:
 * {@code /api/v1/admin/**} (signed-in staff), {@code /api/v1/public/**} (the website) and the
 * page-content resources {@code /api/<resource>} the site reads (home page, navigation, FAQs…).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class TimPteBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(TimPteBackendApplication.class, args);
    }
}
