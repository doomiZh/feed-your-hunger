package com.feedyourhunger.backend.offer;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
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
}
