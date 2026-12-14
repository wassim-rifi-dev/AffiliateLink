package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.model.entity.Click;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ClickRepository extends JpaRepository<Click, Long> {

    boolean existsByClickId(UUID clickId);

    Optional<Click> findByClickId(UUID clickId);

    boolean existsByParticipationIdAndIpHashAndClickedAtAfter(Long participationId, String ipHash, LocalDateTime after);
}
