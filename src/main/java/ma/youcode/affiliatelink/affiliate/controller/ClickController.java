package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.service.ClickService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ClickController {
    private final ClickService clickService;

    @GetMapping("/r/{affiliateCode}")
    public ResponseEntity<Void> click(@PathVariable String affiliateCode, HttpServletRequest request) {
        log.debug("GET /r/{affiliateCode}");

        String redirectUrl = clickService.registerClick(affiliateCode, request);

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(redirectUrl))
                .build();
    }
}
