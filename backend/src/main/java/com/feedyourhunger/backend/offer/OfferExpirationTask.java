package com.feedyourhunger.backend.offer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OfferExpirationTask {

    private static final Logger log = LoggerFactory.getLogger(OfferExpirationTask.class);

    private final OfferService offerService;

    public OfferExpirationTask(OfferService offerService) {
        this.offerService = offerService;
    }

    @Scheduled(cron = "${app.offers.expiration-cron}")
    public void expireOutdatedOffers() {
        int expired = offerService.expireOutdatedOffers();
        log.info("Ofertas vencidas: {}", expired);
    }
}
