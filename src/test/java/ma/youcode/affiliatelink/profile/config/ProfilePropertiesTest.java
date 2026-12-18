package ma.youcode.affiliatelink.profile.config;

import ma.youcode.affiliatelink.profile.model.entity.Admin;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.seeder.AdminSeeder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** affiliate.admin.* is read from application.yaml: changing it changes the seeded admin without recompiling. */
class ProfilePropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer()) // loads src/main/resources/application.yaml
            .withUserConfiguration(ProfilePropertiesConfig.class)
            // neutralise a local .env so the test does not depend on the developer machine
            .withPropertyValues("ADMIN_EMAIL=", "ADMIN_PASSWORD=");

    @Test
    void noAdminConfigured_seedingIsSkipped() {
        contextRunner.run(context -> {
            AdminProperties admin = context.getBean(AdminProperties.class);
            assertThat(admin.isConfigured()).isFalse();

            ProfileRepository repository = mock(ProfileRepository.class);
            new AdminSeeder(repository, NoOpPasswordEncoder.getInstance(), admin).run(new DefaultApplicationArguments());

            verify(repository, never()).save(any());
        });
    }

    @Test
    void invalidAdminEmail_failsValidation() {
        contextRunner
                .withPropertyValues("affiliate.admin.email=not-an-email")
                .run(context -> assertThat(context).getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void configuredAdmin_isSeededWithThoseCredentials() {
        contextRunner
                .withPropertyValues("affiliate.admin.email=boss@affiliate.ma", "affiliate.admin.password=S3cret!")
                .run(context -> {
                    AdminProperties admin = context.getBean(AdminProperties.class);
                    assertThat(admin.isConfigured()).isTrue();

                    ProfileRepository repository = mock(ProfileRepository.class);
                    ArgumentCaptor<Profile> saved = ArgumentCaptor.forClass(Profile.class);
                    org.mockito.Mockito.when(repository.save(saved.capture())).thenAnswer(inv -> inv.getArgument(0));

                    new AdminSeeder(repository, NoOpPasswordEncoder.getInstance(), admin).run(new DefaultApplicationArguments());

                    assertThat(saved.getValue()).isInstanceOf(Admin.class);
                    assertThat(saved.getValue().getEmail()).isEqualTo("boss@affiliate.ma");
                    assertThat(saved.getValue().getPassword()).isEqualTo("S3cret!");
                    assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
                });
    }
}
