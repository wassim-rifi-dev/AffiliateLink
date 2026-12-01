package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadUserByUsername_shouldMapProfileToUserDetails() {
        Publisher publisher = new Publisher();
        publisher.setEmail("pub@email.com");
        publisher.setPassword("hashed");
        publisher.setRole(Role.PUBLISHER);
        when(profileRepository.findByEmail("pub@email.com")).thenReturn(Optional.of(publisher));

        UserDetails details = userDetailsService.loadUserByUsername("pub@email.com");

        assertEquals("pub@email.com", details.getUsername());
        assertEquals("hashed", details.getPassword());
        assertEquals(
                java.util.List.of("ROLE_PUBLISHER"),
                details.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList()
        );
    }

    @Test
    void loadUserByUsername_shouldThrow_whenProfileDoesNotExist() {
        when(profileRepository.findByEmail("unknown@email.com")).thenReturn(Optional.empty());

        assertThrows(ProfileNotExistException.class,
                () -> userDetailsService.loadUserByUsername("unknown@email.com"));
    }
}
