package ma.youcode.affiliatelink.security.service.impl;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class CustomUserDetailsService  implements UserDetailsService {
    private final ProfileRepository profileRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Profile profile = profileRepository.findByEmail(username)
                .orElseThrow(() -> new ProfileNotExistException("Profile not exist with username=" + username));

        return User
                .withUsername(profile.getEmail())
                .password(profile.getPassword())
                .authorities(profile.getRole().name())
                .disabled(profile.getStatus() != ProfileStatus.ACTIVE)
                .accountLocked(profile.getStatus() == ProfileStatus.SUSPENDED)
                .build();
    }
}
