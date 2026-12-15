package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.repository.projection.CampaignClickStats;
import ma.youcode.affiliatelink.affiliate.repository.projection.ClickStats;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import ma.youcode.affiliatelink.affiliate.model.entity.Click;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ClickRepository extends JpaRepository<Click, Long> {

    boolean existsByClickId(UUID clickId);

    Optional<Click> findByClickId(UUID clickId);

    boolean existsByParticipationIdAndIpHashAndClickedAtAfter(Long participationId, String ipHash, LocalDateTime after);

    /** Total and billable clicks of all the publisher's participations. */
    @Query("""
            select new ma.youcode.affiliatelink.affiliate.repository.projection.ClickStats(
                count(c), coalesce(sum(case when c.billable = true then 1L else 0L end), 0L))
            from Click c join Participation p on p.id = c.participationId
            where p.publisherId = :publisherId
            """)
    ClickStats aggregateByPublisherId(@Param("publisherId") Long publisherId);

    /** Total and billable clicks per campaign, for the given campaigns only. */
    @Query("""
            select new ma.youcode.affiliatelink.affiliate.repository.projection.CampaignClickStats(
                p.campaignId, count(c), sum(case when c.billable = true then 1L else 0L end))
            from Click c join Participation p on p.id = c.participationId
            where p.campaignId in :campaignIds
            group by p.campaignId
            """)
    List<CampaignClickStats> aggregateByCampaignIds(@Param("campaignIds") Collection<Long> campaignIds);
}
