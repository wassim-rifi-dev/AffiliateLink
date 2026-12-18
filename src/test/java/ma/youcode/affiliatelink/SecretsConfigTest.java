package ma.youcode.affiliatelink;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Secrets are never written in the repository: application.yaml only references the environment variable,
 * with no default value (${VAR}, not ${VAR:default}), and the prod profile does not override them.
 * The raw yaml is read on purpose: a local .env would otherwise hide a default value.
 */
class SecretsConfigTest {

    private static final YamlPropertySourceLoader LOADER = new YamlPropertySourceLoader();

    private static Object rawValue(String file, String property) throws IOException {
        List<PropertySource<?>> sources = LOADER.load(file, new ClassPathResource(file));
        return sources.stream()
                .map(source -> source.getProperty(property))
                .filter(value -> value != null)
                .map(Object::toString)
                .findFirst()
                .orElse(null);
    }

    @Test
    void secrets_comeFromEnvironmentWithoutDefault() throws IOException {
        assertThat(rawValue("application.yaml", "spring.datasource.password")).isEqualTo("${DB_PASSWORD}");
        assertThat(rawValue("application.yaml", "affiliate.jwt.secret")).isEqualTo("${JWT_SECRET}");
    }

    @Test
    void prodProfile_doesNotOverrideSecrets() throws IOException {
        assertThat(rawValue("application-prod.yaml", "spring.datasource.password")).isNull();
        assertThat(rawValue("application-prod.yaml", "affiliate.jwt.secret")).isNull();
    }

    @Test
    void devProfile_doesNotHardcodeSecrets() throws IOException {
        assertThat(rawValue("application-dev.yaml", "spring.datasource.password")).isNull();
        assertThat(rawValue("application-dev.yaml", "affiliate.jwt.secret")).isNull();
    }
}
