package ma.youcode.affiliatelink.affiliate.model.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;

import java.time.LocalDateTime;

@Builder
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(
        name = "affiliate_participations",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_participation_publisher_campaign", columnNames = {"publisher_id", "campaign_id"}),
                @UniqueConstraint(name = "uk_participation_affiliate_code", columnNames = {"affiliate_code"})
        }
)
public class Participation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "affiliate_code", nullable = false, length = 32)
    private String affiliateCode;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipationStatus status = ParticipationStatus.ACTIVE;

    @Builder.Default
    @Column(name = "joined_at", nullable = false, updatable = false)
    private LocalDateTime joinedAt = LocalDateTime.now();
}
