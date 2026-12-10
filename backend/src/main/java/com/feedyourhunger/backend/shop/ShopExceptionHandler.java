package com.feedyourhunger.backend.shop;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ShopExceptionHandler {

    private static final String EMAIL_ALREADY_USED = "Ya existe una cuenta con ese correo.";

    @ExceptionHandler(ShopNotFoundException.class)
    ProblemDetail handleShopNotFound(ShopNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No encontramos ese comercio.");
    }

    @ExceptionHandler(ShopEmailAlreadyUsedException.class)
    ProblemDetail handleEmailAlreadyUsed(ShopEmailAlreadyUsedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, EMAIL_ALREADY_USED);
        problem.setProperty("errores", Map.of("correo", EMAIL_ALREADY_USED));
        return problem;
    }

    @ExceptionHandler(ShopStateException.class)
    ProblemDetail handleShopState(ShopStateException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(InvalidLogoException.class)
    ProblemDetail handleInvalidLogo(InvalidLogoException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setProperty("errores", Map.of("logo", exception.getMessage()));
        return problem;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail handleTooLarge(MaxUploadSizeExceededException exception) {
        String message = "Sube una imagen PNG, JPG o WebP de 2 MB como máximo.";
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
        problem.setProperty("errores", Map.of("logo", message));
        return problem;
    }

    @ExceptionHandler(LogoStorageException.class)
    ProblemDetail handleLogoStorage(LogoStorageException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, exception.getMessage());
    }
}
