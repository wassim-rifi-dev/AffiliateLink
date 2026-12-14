package ma.youcode.affiliatelink.affiliate.model.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.youcode.affiliatelink.affiliate.model.enums.ConversionStatus;
import ma.youcode.affiliatelink.affiliate.model.enums.ConversionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(
        name = "conversions",
        uniqueConstraints = @UniqueConstraint(name = "uk_conversion_click_order", columnNames = {"click_id", "order_id"})
)
public class Conversion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "click_id", nullable = false, updatable = false)
    private UUID clickId;

    @Column(name = "participation_id", nullable = false, updatable = false)
    private Long participationId;

    @Column(name = "campaign_id", nullable = false, updatable = false)
    private Long campaignId;

    @Column(name = "publisher_id", nullable = false, updatable = false)
    private Long publisherId;

    /** Advertiser-side identifier of the order/lead: makes the postback idempotent. */
    @Column(name = "order_id", nullable = false, length = 100, updatable = false)
    private String orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private ConversionType type;

    @Column(precision = 12, scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal commission;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConversionStatus status = ConversionStatus.PENDING;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
