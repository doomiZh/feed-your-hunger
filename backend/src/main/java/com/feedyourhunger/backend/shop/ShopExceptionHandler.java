package com.feedyourhunger.backend.shop;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ShopExceptionHandler {

    @ExceptionHandler(ShopNotFoundException.class)
    ProblemDetail handleShopNotFound(ShopNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No encontramos ese comercio.");
    }
}
