package com.ethica.marketplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.LinkedHashMap;
import java.util.Map;

@SpringBootApplication
@EnableAsync
public class MarketplaceApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(MarketplaceApplication.class);
        application.addInitializers(new LegacyKeyInitializer());
        application.run(args);
    }

    private static final class LegacyKeyInitializer
            implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            ConfigurableEnvironment env = context.getEnvironment();
            Map<String, Object> mapped = new LinkedHashMap<>();
            copy(env, mapped, "spring.datasource.url", "spring_datasource_url");
            copy(env, mapped, "spring.datasource.username", "spring_datasource_username");
            copy(env, mapped, "spring.datasource.password", "spring_datasource_password");
            copy(env, mapped, "app.payment.webhook-secret", "payment_webhook-secret");
            copy(env, mapped, "app.mail.from", "app_mail_from");
            copy(env, mapped, "app.frontend-url", "frontend-url");
            copy(env, mapped, "app.cors.allowed-origins", "cors_allowed-origins");
            copy(env, mapped, "app.admin.bootstrap-email", "admin_bootstrap-email");
            copy(env, mapped, "app.admin.bootstrap-password", "admin_bootstrap-password");
            if (!mapped.isEmpty()) {
                env.getPropertySources().addFirst(new MapPropertySource("legacyKeys", mapped));
            }
        }

        private static void copy(ConfigurableEnvironment env, Map<String, Object> target,
                                 String destination, String sourceKey) {
            String value = env.getProperty(sourceKey);
            if (value != null) {
                target.put(destination, value);
            }
        }
    }
}