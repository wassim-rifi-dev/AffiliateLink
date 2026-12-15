package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.repository.projection.CampaignCount;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import ma.youcode.affiliatelink.affiliate.model.entity.Conversion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {

    Optional<Conversion> findByClickIdAndOrderId(UUID clickId, String orderId);

    /** SELECT COUNT(*) FROM conversions WHERE publisher_id = ? */
    long countByPublisherId(Long publisherId);

    @Query("""
            select new ma.youcode.affiliatelink.affiliate.repository.projection.CampaignCount(c.campaignId, count(c))
            from Conversion c
            where c.campaignId in :campaignIds
            group by c.campaignId
            """)
    List<CampaignCount> countByCampaignIds(@Param("campaignIds") Collection<Long> campaignIds);
}
