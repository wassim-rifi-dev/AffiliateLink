package ma.youcode.affiliatelink.profile.services;

import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.mapper.PublisherMapper;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import ma.youcode.affiliatelink.profile.service.impl.PublisherServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PublisherServiceImplTest {

    @Mock
    private PublisherRepository publisherRepository;

    @Mock
    private PublisherMapper publisherMapper;

    @InjectMocks
    private PublisherServiceImpl publisherService;

    @Test
    void getAllPublisher_shouldReturnMappedList() {

        // Arrange
        Publisher publisher1 = new Publisher();
        Publisher publisher2 = new Publisher();

        List<Publisher> publishers = List.of(publisher1, publisher2);

        PublisherResponseDTO responseDTO1 = PublisherResponseDTO.builder()
                .id(1L)
                .email("test1@email.com")
                .firstName("John")
                .lastName("Doe")
                .niche(Niche.TECH)
                .bio("Tech content creator")
                .country("Morocco")
                .status(ProfileStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        PublisherResponseDTO responseDTO2 = PublisherResponseDTO.builder()
                .id(2L)
                .email("test2@email.com")
                .firstName("Jane")
                .lastName("Smith")
                .niche(Niche.GAMING)
                .bio("Gaming streamer")
                .country("France")
                .status(ProfileStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .build();

        when(publisherRepository.findAll()).thenReturn(publishers);
        when(publisherMapper.toResponseDTO(publisher1)).thenReturn(responseDTO1);
        when(publisherMapper.toResponseDTO(publisher2)).thenReturn(responseDTO2);

        // Act
        List<PublisherResponseDTO> result = publisherService.getAllPublisher();

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(List.of(responseDTO1, responseDTO2), result);

        // Verify
        verify(publisherRepository).findAll();
        verify(publisherMapper).toResponseDTO(publisher1);
        verify(publisherMapper).toResponseDTO(publisher2);
    }

    @Test
    void getAllPublisher_shouldReturnEmptyList_whenNoPublishers() {

        // Arrange
        Publisher publisher = new Publisher();

        when(publisherRepository.findAll()).thenReturn(List.of());

        // Act
        List<PublisherResponseDTO> result = publisherService.getAllPublisher();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        // Verify
        verify(publisherRepository).findAll();
        verify(publisherMapper, never()).toResponseDTO(publisher);
    }

    @Test
    void getPublisherById_shouldReturnResponseDTO_whenPublisherExists() {

        // Arrange
        Long id = 1L;

        Publisher publisher = new Publisher();
        publisher.setEmail("test@email.com");
        authenticateAs("test@email.com");

        PublisherResponseDTO responseDTO = PublisherResponseDTO.builder()
                .id(id)
                .email("test@email.com")
                .firstName("John")
                .lastName("Doe")
                .niche(Niche.TECH)
                .bio("Tech content creator")
                .country("Morocco")
                .status(ProfileStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .build();

        when(publisherRepository.findById(id)).thenReturn(Optional.of(publisher));
        when(publisherMapper.toResponseDTO(publisher)).thenReturn(responseDTO);

        // Act
        PublisherResponseDTO result = publisherService.getPublisherById(id);

        // Assert
        assertNotNull(result);
        assertEquals(responseDTO, result);

        // Verify
        verify(publisherRepository).findById(id);
        verify(publisherMapper).toResponseDTO(publisher);
    }

    @Test
    void getPublisherById_shouldThrowNotFound_whenProfileBelongsToAnotherUser() {

        // Arrange
        Long id = 1L;

        Publisher publisher = new Publisher();
        publisher.setEmail("owner@email.com");
        authenticateAs("other@email.com");

        when(publisherRepository.findById(id)).thenReturn(Optional.of(publisher));

        // Act & Assert
        assertThrows(ProfileNotExistException.class, () -> publisherService.getPublisherById(id));

        verify(publisherMapper, never()).toResponseDTO(publisher);
    }

    @Test
    void getPublisherById_shouldAllowAdmin_onAnyProfile() {
        Long id = 1L;
        Publisher publisher = new Publisher();
        publisher.setEmail("owner@email.com");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@email.com", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        PublisherResponseDTO dto = PublisherResponseDTO.builder().id(id).build();

        when(publisherRepository.findById(id)).thenReturn(Optional.of(publisher));
        when(publisherMapper.toResponseDTO(publisher)).thenReturn(dto);

        assertEquals(dto, publisherService.getPublisherById(id));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of()));
    }

    @Test
    void getPublisherById_shouldThrowProfileNotExistException_whenPublisherNotFound() {

        // Arrange
        Long id = 1L;

        Publisher publisher = new Publisher();

        when(publisherRepository.findById(id)).thenReturn(Optional.empty());

        // Act
        ProfileNotExistException exception = assertThrows(
                ProfileNotExistException.class,
                () -> publisherService.getPublisherById(id)
        );

        // Assert
        assertNotNull(exception);
        assertEquals("Publisher not found with id: " + id, exception.getMessage());

        // Verify
        verify(publisherRepository).findById(id);
        verify(publisherMapper, never()).toResponseDTO(publisher);
    }
}
