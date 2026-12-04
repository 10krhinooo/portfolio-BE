package com.kimangaVictor.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * Refuses to start a deployed instance that still hashes visitors with the placeholder salt.
 *
 * <p>The placeholder is public in this repository, so visitor hashes made with it can be reversed
 * by brute-forcing the IPv4 space. "Deployed" means Railway's {@code RAILWAY_ENVIRONMENT} or a
 * {@code DATABASE_URL} is present, or the {@code prod} profile is active. A {@code test},
 * {@code local} or {@code dev} profile always opts out, and a plain {@code ./mvnw spring-boot:run}
 * on the H2 default is never considered deployed.
 */
@Component
public class AnalyticsSaltGuard implements InitializingBean {

    /** Must match the {@code ANALYTICS_SALT} fallback in {@code application.properties}. */
    static final String PLACEHOLDER_SALT = "change-me-in-production";

    private final PortfolioProperties properties;
    private final Environment environment;

    public AnalyticsSaltGuard(PortfolioProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        String salt = properties.analytics().salt();
        boolean placeholder = salt == null || salt.isBlank() || PLACEHOLDER_SALT.equals(salt);
        if (placeholder && isDeployed()) {
            throw new IllegalStateException(
                    "ANALYTICS_SALT is unset or still the placeholder '" + PLACEHOLDER_SALT + "'. "
                            + "Set ANALYTICS_SALT to a long random secret before deploying, or run with "
                            + "the 'local' profile for development against an external database.");
        }
    }

    private boolean isDeployed() {
        if (environment.acceptsProfiles(Profiles.of("test | local | dev"))) {
            return false;
        }
        return isSet("RAILWAY_ENVIRONMENT")
                || isSet("DATABASE_URL")
                || environment.acceptsProfiles(Profiles.of("prod"));
    }

    private boolean isSet(String key) {
        String value = environment.getProperty(key);
        return value != null && !value.isBlank();
    }
}
