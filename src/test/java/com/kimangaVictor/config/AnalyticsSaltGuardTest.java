package com.kimangaVictor.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnalyticsSaltGuardTest {

    private static PortfolioProperties withSalt(String salt) {
        return new PortfolioProperties(
                new PortfolioProperties.Cors(List.of()),
                new PortfolioProperties.Contact(5, 4000),
                new PortfolioProperties.Github("10krhinooo", "", List.of()),
                new PortfolioProperties.Admin(""),
                new PortfolioProperties.Analytics(salt, 60),
                new PortfolioProperties.Seed(false));
    }

    @Test
    void placeholderSalt_onRailway_failsStartup() {
        MockEnvironment env = new MockEnvironment().withProperty("RAILWAY_ENVIRONMENT", "production");

        assertThatThrownBy(() -> new AnalyticsSaltGuard(withSalt(AnalyticsSaltGuard.PLACEHOLDER_SALT), env)
                .afterPropertiesSet())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ANALYTICS_SALT");
    }

    @Test
    void placeholderSalt_withDatabaseUrl_failsStartup() {
        MockEnvironment env = new MockEnvironment().withProperty("DATABASE_URL", "jdbc:postgresql://db/app");

        assertThatThrownBy(() -> new AnalyticsSaltGuard(withSalt(AnalyticsSaltGuard.PLACEHOLDER_SALT), env)
                .afterPropertiesSet())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void placeholderSalt_locally_isAllowed() {
        assertThatCode(() -> new AnalyticsSaltGuard(withSalt(AnalyticsSaltGuard.PLACEHOLDER_SALT),
                new MockEnvironment()).afterPropertiesSet())
                .doesNotThrowAnyException();
    }

    @Test
    void placeholderSalt_withLocalProfile_isAllowedEvenWithDatabaseUrl() {
        MockEnvironment env = new MockEnvironment().withProperty("DATABASE_URL", "jdbc:postgresql://localhost/app");
        env.setActiveProfiles("local");

        assertThatCode(() -> new AnalyticsSaltGuard(withSalt(AnalyticsSaltGuard.PLACEHOLDER_SALT), env)
                .afterPropertiesSet())
                .doesNotThrowAnyException();
    }

    @Test
    void realSalt_onRailway_isAllowed() {
        MockEnvironment env = new MockEnvironment().withProperty("RAILWAY_ENVIRONMENT", "production");

        assertThatCode(() -> new AnalyticsSaltGuard(withSalt("a-real-secret"), env).afterPropertiesSet())
                .doesNotThrowAnyException();
    }
}
