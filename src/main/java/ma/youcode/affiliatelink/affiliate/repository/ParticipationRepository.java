package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    /** One UPDATE statement for all the campaign's participations (no entity loaded). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Participation p set p.status = :target
            where p.campaignId = :campaignId and p.status = :current
            """)
    int updateStatusByCampaignId(@Param("campaignId") Long campaignId,
                                 @Param("current") ParticipationStatus current,
                                 @Param("target") ParticipationStatus target);


    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    boolean existsByAffiliateCode(String affiliateCode);

    Optional<Participation> findByAffiliateCode(String affiliateCode);

    Page<Participation> findByPublisherId(Long publisherId, Pageable pageable);

    Page<Participation> findByPublisherIdAndStatus(Long publisherId, ParticipationStatus status, Pageable pageable);
}
