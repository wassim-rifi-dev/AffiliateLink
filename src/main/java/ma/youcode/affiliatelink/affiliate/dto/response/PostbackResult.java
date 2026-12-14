package ma.youcode.affiliatelink.affiliate.dto.response;

/**
 * Outcome of a postback: {@code created} is false when the same postback was already received
 * (idempotent replay), so the controller can answer 200 instead of 201.
 */
public record PostbackResult(ConversionResponseDTO conversion, boolean created) {}
