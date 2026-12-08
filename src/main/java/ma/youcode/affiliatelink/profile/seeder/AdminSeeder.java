package ma.youcode.affiliatelink.profile.seeder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.model.entity.Admin;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Creates the initial admin account at startup when no admin exists yet.
 * Credentials come from the ADMIN_EMAIL / ADMIN_PASSWORD environment variables.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

    private final ProfileRepository profileRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${admin.email:}")
    private String adminEmail;

    @Value("${admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (profileRepository.existsByRole(Role.ADMIN)) {
            log.debug("Admin account already exists, skipping seeding.");
            return;
        }

        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            log.warn("No admin account exists and ADMIN_EMAIL / ADMIN_PASSWORD are not set: admin seeding skipped.");
            return;
        }

        if (profileRepository.existsByEmail(adminEmail)) {
            log.warn("Admin seeding skipped: the configured admin email is already used by a non-admin profile.");
            return;
        }

        Admin admin = Admin.builder()
                .email(adminEmail)
                .password(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .status(ProfileStatus.ACTIVE)
                .build();

        Admin saved = profileRepository.save(admin);

        log.info("Admin account created: profileId={}", saved.getId());
    }
}
