package ma.youcode.affiliatelink.affiliate.repository.projection;

/** Result of COUNT / SUM(CASE billable) over clicks. */
public record ClickStats(Long total, Long billable) {}
