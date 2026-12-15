package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.response.CampaignDashboardResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PublisherDashboardResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DashboardService {

    /** Indicators of the connected publisher, computed with SQL aggregations. */
    PublisherDashboardResponseDTO getPublisherDashboard();

    /** Indicators of the connected advertiser, one row per campaign, paginated. */
    Page<CampaignDashboardResponseDTO> getAdvertiserDashboard(Pageable pageable);
}
