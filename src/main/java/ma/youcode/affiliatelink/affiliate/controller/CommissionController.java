package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.request.RejectCommissionRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.request.ReviewCommissionRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.EarningsResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.service.CommissionService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping({"/api/v1/commissions", "/api/commissions"})
@RequiredArgsConstructor
public class CommissionController {
    private final CommissionService commissionService;

    @PreAuthorize("hasAnyRole('ADVERTISER', 'PUBLISHER')")
    @GetMapping
    public ResponseEntity<PagedModel<CommissionResponseDTO>> getMyCommissions(
            @RequestParam(required = false) CommissionStatus status,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.debug("GET /api/commissions: status={}, page={}, size={}",
                status, pageable.getPageNumber(), pageable.getPageSize());

        return ResponseEntity.ok(new PagedModel<>(commissionService.getMyCommissions(status, pageable)));
    }

    @PreAuthorize("hasRole('PUBLISHER')")
    @GetMapping("/earnings")
    public ResponseEntity<EarningsResponseDTO> getMyEarnings() {
        log.debug("GET /api/commissions/earnings");

        return ResponseEntity.ok(commissionService.getMyEarnings());
    }

    /**
     * Feature 5 — review of a commission by the advertiser who owns its campaign.
     * {"decision": "VALIDER"} or {"decision": "REFUSER", "reason": "..."}.
     * RBAC: ADVERTISER only. Ownership: the commission must belong to one of their campaigns (else 403).
     * A VALIDEE or REFUSEE commission can no longer change (409).
     */
    @PreAuthorize("hasRole('ADVERTISER')")
    @PatchMapping("/{id}")
    public ResponseEntity<CommissionResponseDTO> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewCommissionRequestDTO dto
    ) {
        log.debug("PATCH /api/v1/commissions/{}: decision={}", id, dto.decision());

        return ResponseEntity.ok(commissionService.review(id, dto.decision(), dto.reason()));
    }

    @PreAuthorize("hasRole('ADVERTISER')")
    @PatchMapping("/{id}/approve")
    public ResponseEntity<CommissionResponseDTO> approve(@PathVariable Long id) {
        log.debug("PATCH /api/commissions/{}/approve", id);

        return ResponseEntity.ok(commissionService.approve(id));
    }

    @PreAuthorize("hasRole('ADVERTISER')")
    @PatchMapping("/{id}/reject")
    public ResponseEntity<CommissionResponseDTO> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectCommissionRequestDTO dto
    ) {
        log.debug("PATCH /api/commissions/{}/reject", id);

        return ResponseEntity.ok(commissionService.reject(id, dto.reason()));
    }
}
