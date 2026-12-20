package com.feedyourhunger.backend.offer;

public class OfferNotFoundException extends RuntimeException {

    public OfferNotFoundException(Long id) {
        super("Oferta no visible: " + id);
    }
}
