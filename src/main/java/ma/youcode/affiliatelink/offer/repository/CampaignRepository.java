package ma.youcode.affiliatelink.offer.repository;

import ma.youcode.affiliatelink.offer.CampaignBudgetInfo;
import ma.youcode.affiliatelink.offer.model.entity.Campaign;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign , Long> {

    Page<Campaign> findByStatus(CampaignStatus status, Pageable pageable);

    List<Campaign> findByOfferAdvertiserIdAndStatus(Long advertiserId, CampaignStatus status);

    boolean existsByIdAndStatus(Long id, CampaignStatus status);

    @Query("select c.offer.landingUrl from Campaign c where c.id = :id")
    Optional<String> findLandingUrlByCampaignId(@Param("id") Long id);

    /** One page of the advertiser's campaigns with their budget, computed by the database. */
    @Query(value = """
            select new ma.youcode.affiliatelink.offer.CampaignBudgetInfo(
                c.id, c.name, c.status, c.budget, c.reservedBudget, c.budget - c.reservedBudget)
            from Campaign c
            where c.offer.advertiserId = :advertiserId
            """,
            countQuery = "select count(c) from Campaign c where c.offer.advertiserId = :advertiserId")
    Page<CampaignBudgetInfo> findBudgetsByAdvertiserId(@Param("advertiserId") Long advertiserId, Pageable pageable);
}
