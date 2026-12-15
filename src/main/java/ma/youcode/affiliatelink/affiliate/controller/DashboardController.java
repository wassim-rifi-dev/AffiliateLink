package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.response.CampaignDashboardResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PublisherDashboardResponseDTO;
import ma.youcode.affiliatelink.affiliate.service.DashboardService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService dashboardService;

    /** Publisher dashboard: clicks, billable / non-billable clicks, conversions, earnings, commissions by status. */
    @PreAuthorize("hasRole('PUBLISHER')")
    @GetMapping("/publisher")
    public ResponseEntity<PublisherDashboardResponseDTO> getPublisherDashboard() {
        log.debug("GET /api/v1/dashboard/publisher");

        return ResponseEntity.ok(dashboardService.getPublisherDashboard());
    }

    /** Advertiser dashboard: the same indicators per campaign, plus consumed / remaining budget. Paginated. */
    @PreAuthorize("hasRole('ADVERTISER')")
    @GetMapping("/advertiser")
    public ResponseEntity<PagedModel<CampaignDashboardResponseDTO>> getAdvertiserDashboard(
            @PageableDefault(size = 10) Pageable pageable
    ) {
        log.debug("GET /api/v1/dashboard/advertiser: page={}, size={}",
                pageable.getPageNumber(), pageable.getPageSize());

        // fixed order: a client-supplied sort could target a non-existent field of the aggregation query
        Pageable newestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));

        return ResponseEntity.ok(new PagedModel<>(dashboardService.getAdvertiserDashboard(newestFirst)));
    }
}
