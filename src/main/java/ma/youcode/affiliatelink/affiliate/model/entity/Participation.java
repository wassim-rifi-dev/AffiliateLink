package ma.youcode.affiliatelink.affiliate.model.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;

import java.time.LocalDateTime;

@Builder
@Getter
@Entity
@Table(name = "participations")
public class Participation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long publisherId;

    @Column(nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private String affiliateCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ParticipationStatus status = ParticipationStatus.ACTIVE;

    @Column(nullable = false)
    private LocalDateTime joinedAt = LocalDateTime.now();
}
