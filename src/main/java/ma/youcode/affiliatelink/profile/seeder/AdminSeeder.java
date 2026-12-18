package ma.youcode.affiliatelink.profile.seeder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.config.AdminProperties;
import ma.youcode.affiliatelink.profile.model.entity.Admin;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the initial admin account at startup when no admin exists yet.
 * Credentials come from affiliate.admin.email / affiliate.admin.password (ADMIN_EMAIL / ADMIN_PASSWORD).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

    private final ProfileRepository profileRepository;

    private final PasswordEncoder passwordEncoder;

    private final AdminProperties adminProperties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (profileRepository.existsByRole(Role.ADMIN)) {
            log.debug("Admin account already exists, skipping seeding.");
            return;
        }

        if (!adminProperties.isConfigured()) {
            log.warn("No admin account exists and ADMIN_EMAIL / ADMIN_PASSWORD are not set: admin seeding skipped.");
            return;
        }

        if (profileRepository.existsByEmail(adminProperties.email())) {
            log.warn("Admin seeding skipped: the configured admin email is already used by a non-admin profile.");
            return;
        }

        Admin admin = Admin.builder()
                .email(adminProperties.email())
                .password(passwordEncoder.encode(adminProperties.password()))
                .role(Role.ADMIN)
                .status(ProfileStatus.ACTIVE)
                .build();

        Admin saved = profileRepository.save(admin);

        log.info("Admin account created: profileId={}", saved.getId());
    }
}
