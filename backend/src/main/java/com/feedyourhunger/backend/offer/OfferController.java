package com.feedyourhunger.backend.offer;

import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping("/api/v1/offers")
    public OfferPageResponse visibleOffers(@Valid @ModelAttribute OfferSearchParams params) {
        return offerService.visibleOffers(params);
    }

    @GetMapping("/api/v1/offers/{id}")
    public OfferDetailResponse detail(@PathVariable Long id, Authentication authentication) {
        return offerService.detail(id, email(authentication));
    }

    private static String email(Authentication authentication) {
        if (authentication == null
                || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return null;
        }
        return authentication.getName();
    }
}
