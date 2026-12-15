package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.service.PostbackService;
import ma.youcode.affiliatelink.affiliate.ratelimit.PostbackRateLimiter;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class PostbackController {
    private final PostbackService postbackService;

    private final PostbackRateLimiter postbackRateLimiter;

    /** Called by the advertiser's server when a visitor converts after clicking an affiliate link. */
    @PreAuthorize("hasRole('ADVERTISER')")
    @PostMapping("/api/postbacks")
    public ResponseEntity<ConversionResponseDTO> postback(
            @Valid @RequestBody PostbackRequestDTO dto,
            Authentication authentication
    ) {
        log.debug("POST /api/postbacks: type={}", dto.type());

        // per-advertiser limit, checked before any database work (429 + Retry-After when exceeded)
        postbackRateLimiter.consume(authentication.getName());

        PostbackResult result = postbackService.declareConversion(dto);

        return ResponseEntity
                .status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.conversion());
    }
}
