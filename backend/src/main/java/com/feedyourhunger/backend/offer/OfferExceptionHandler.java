package com.feedyourhunger.backend.offer;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class OfferExceptionHandler {

    static final String OFFER_NOT_FOUND = "Esta oferta ya no está disponible.";

    @ExceptionHandler(OfferNotFoundException.class)
    ProblemDetail handleOfferNotFound(OfferNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, OFFER_NOT_FOUND);
    }
}
