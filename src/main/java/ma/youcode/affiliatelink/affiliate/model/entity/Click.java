package ma.youcode.affiliatelink.affiliate.model.entity;

import java.time.LocalDateTime;
import java.util.UUID;

public class Click {

    private Long id;

    private UUID clickId;

    private Long participationId;

    private String ipHash;

    private boolean billable;

    private LocalDateTime clickedAt;
}
