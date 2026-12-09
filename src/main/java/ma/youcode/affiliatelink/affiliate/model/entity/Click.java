package ma.youcode.affiliatelink.affiliate.model.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(
        name = "clicks",
        uniqueConstraints = @UniqueConstraint(name = "uk_click_click_id", columnNames = {"click_id"}),
        indexes = @Index(name = "idx_click_participation_ip", columnList = "participation_id, ip_hash, clicked_at")
)
public class Click {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "click_id", nullable = false, updatable = false)
    private UUID clickId;

    @Column(name = "participation_id", nullable = false, updatable = false)
    private Long participationId;

    @Column(name = "ip_hash", nullable = false, length = 64, updatable = false)
    private String ipHash;

    @Column(nullable = false)
    private boolean billable;

    @Builder.Default
    @Column(name = "clicked_at", nullable = false, updatable = false)
    private LocalDateTime clickedAt = LocalDateTime.now();
}
