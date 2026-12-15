package ma.youcode.affiliatelink.affiliate.model.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;
import ma.youcode.affiliatelink.common.exception.InvalidStatusTransitionException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(
        name = "commissions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_commission_conversion", columnNames = {"conversion_id"}),
                @UniqueConstraint(name = "uk_commission_click", columnNames = {"click_id"})
        },
        indexes = {
                @Index(name = "idx_commission_advertiser_status", columnList = "advertiser_id, status"),
                @Index(name = "idx_commission_publisher_status", columnList = "publisher_id, status")
        }
)
public class Commission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Conversion that generated the commission (CPL / CPA). Null for a CPC commission. */
    @Column(name = "conversion_id", updatable = false)
    private Long conversionId;

    /** Billable click that generated the commission (CPC only). */
    @Column(name = "click_id", updatable = false)
    private UUID clickId;

    @Column(name = "campaign_id", nullable = false, updatable = false)
    private Long campaignId;

    @Column(name = "publisher_id", nullable = false, updatable = false)
    private Long publisherId;

    @Column(name = "advertiser_id", nullable = false, updatable = false)
    private Long advertiserId;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal amount;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommissionStatus status = CommissionStatus.EN_ATTENTE;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    public void approve() {
        changeStatus(CommissionStatus.VALIDEE);
    }

    public void reject(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required to refuse a commission");
        }
        changeStatus(CommissionStatus.REFUSEE);
        this.rejectionReason = reason.trim();
    }

    private void changeStatus(CommissionStatus target) {
        if (!status.canChangeStatus(target)) {
            throw new InvalidStatusTransitionException(
                    "Invalid status transition: " + status + " -> " + target);
        }
        this.status = target;
        this.decidedAt = LocalDateTime.now();
    }
}
