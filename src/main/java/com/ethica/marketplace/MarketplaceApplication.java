package com.ethica.marketplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.LinkedHashMap;
import java.util.Map;

@SpringBootApplication
@EnableAsync
public class MarketplaceApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(MarketplaceApplication.class);
        application.setDefaultProperties(java.util.Map.of(
                "FLYWAY_ENABLED", "true",
                "SMTP_BREVO_MAIL_HOST", "smtp-relay.brevo.com",
                "SMTP_BREVO_MAIL_PORT", "587"
        ));
        application.addInitializers(new DatasourcePropertyInitializer());
        application.run(args);
    }

    /** Supports the legacy underscore-form datasource keys in existing profile YAML. */
    private static final class DatasourcePropertyInitializer
            implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            ConfigurableEnvironment environment = context.getEnvironment();
            Map<String, Object> normalized = new LinkedHashMap<>();
            copyIfPresent(environment, normalized, "spring.datasource.url", "spring_datasource_url");
            copyIfPresent(environment, normalized, "spring.datasource.username", "spring_datasource_username",
                    "spring_datasource_ username");
            copyIfPresent(environment, normalized, "spring.datasource.password", "spring_datasource_password");
            copyIfPresent(environment, normalized, "spring.datasource.driver-class-name",
                    "spring_datasource_driver_class_name");
            copyIfPresent(environment, normalized, "app.payment.webhook-secret", "payment_webhook-secret");
            copyIfPresent(environment, normalized, "app.mail.from", "app_mail_from");
            copyIfPresent(environment, normalized, "app.frontend-url", "frontend-url");
            copyIfPresent(environment, normalized, "app.cors.allowed-origins", "cors_allowed-origins");
            copyIfPresent(environment, normalized, "app.admin.bootstrap-email", "admin_bootstrap-email");
            copyIfPresent(environment, normalized, "app.admin.bootstrap-password", "admin_bootstrap-password");
            if (environment.acceptsProfiles(Profiles.of("dev"))
                    && environment.getProperty("app.payment.webhook-secret") == null) {
                normalized.put("app.payment.webhook-secret", "local-dev-webhook-secret-change-before-deployment");
            }
            if (!normalized.isEmpty()) {
                environment.getPropertySources().addFirst(new MapPropertySource("legacyDatasourceKeys", normalized));
            }
        }

        private static void copyIfPresent(ConfigurableEnvironment environment, Map<String, Object> target,
                                          String destination, String... sourceKeys) {
            for (String sourceKey : sourceKeys) {
                String value = environment.getProperty(sourceKey);
                if (value != null) {
                    target.put(destination, value);
                    return;
                }
            }
        }
    }
}
