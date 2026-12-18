package ma.youcode.affiliatelink;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * application.yaml holds the common values, application-dev.yaml / application-prod.yaml the per-environment ones.
 * The profile is chosen with the SPRING_PROFILES_ACTIVE environment variable, simulated here.
 */
class ProfilesConfigTest {

    /** Variables of a fake process environment, as the platform would set them. */
    private static ApplicationContextRunner withEnvironmentVariables(Map<String, Object> variables) {
        Map<String, Object> env = new HashMap<>(variables);
        env.putIfAbsent("JWT_SECRET", "a-test-secret-of-at-least-32-bytes!!");
        ApplicationContextInitializer<ConfigurableApplicationContext> fakeEnv = context ->
                context.getEnvironment().getPropertySources().addFirst(new SystemEnvironmentPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, env));
        return new ApplicationContextRunner()
                .withInitializer(fakeEnv)                                  // env variables first...
                .withInitializer(new ConfigDataApplicationContextInitializer()); // ...then the yaml files
    }

    @Test
    void withoutProfile_devIsActiveByDefault() {
        withEnvironmentVariables(Map.of()).run(context -> {
            Environment env = context.getEnvironment();
            assertThat(env.getActiveProfiles()).isEmpty();
            assertThat(env.getDefaultProfiles()).containsExactly("dev");
            assertDev(env);
        });
    }

    @Test
    void devProfile_localDatabaseShowSqlAndTextLogs() {
        withEnvironmentVariables(Map.of("SPRING_PROFILES_ACTIVE", "dev")).run(context -> {
            assertThat(context.getEnvironment().getActiveProfiles()).containsExactly("dev");
            assertDev(context.getEnvironment());
        });
    }

    @Test
    void prodProfile_validateSchemaNoSqlAndJsonLogs() {
        withEnvironmentVariables(Map.of(
                "SPRING_PROFILES_ACTIVE", "prod",
                "DB_URL", "jdbc:postgresql://db.internal:5432/affiliatelink",
                "DB_USERNAME", "affiliate_prod",
                "AFFILIATE_LINK_BASE_URL", "https://go.affiliate.ma/r")).run(context -> {
            Environment env = context.getEnvironment();
            assertThat(env.getActiveProfiles()).containsExactly("prod");

            assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
            assertThat(env.getProperty("spring.jpa.show-sql", Boolean.class)).isFalse();
            assertThat(env.getProperty("logging.structured.format.console")).isEqualTo("ecs");
            assertThat(env.getProperty("logging.structured.format.file")).isEqualTo("ecs");
            assertThat(env.getProperty("spring.docker.compose.enabled", Boolean.class)).isFalse();

            // database and public URL come from the environment, never from a local default
            assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:postgresql://db.internal:5432/affiliatelink");
            assertThat(env.getProperty("spring.datasource.username")).isEqualTo("affiliate_prod");
            assertThat(env.getProperty("affiliate.link.base-url")).isEqualTo("https://go.affiliate.ma/r");

            assertCommonValues(env);
        });
    }

    private static void assertDev(Environment env) {
        assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:postgresql://localhost:5432/affiliatelink_db");
        assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("update");
        assertThat(env.getProperty("spring.jpa.show-sql", Boolean.class)).isTrue();
        assertThat(env.getProperty("logging.structured.format.console")).isNull(); // plain text pattern
        assertThat(env.getProperty("affiliate.link.base-url")).isEqualTo("http://localhost:8080/r");
        assertCommonValues(env);
    }

    /** Values defined once in application.yaml, identical for every profile. */
    private static void assertCommonValues(Environment env) {
        assertThat(env.getProperty("spring.application.name")).isEqualTo("affiliatelink");
        assertThat(env.getProperty("affiliate.attribution.window")).isEqualTo("30d");
        assertThat(env.getProperty("affiliate.postback.rate-limit")).isEqualTo("5");
        assertThat(env.getProperty("logging.file.name")).isEqualTo("logs/affiliatelink.log");
    }
}
