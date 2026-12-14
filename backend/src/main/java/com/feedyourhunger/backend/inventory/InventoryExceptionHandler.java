package com.feedyourhunger.backend.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class InventoryExceptionHandler {

    @ExceptionHandler(IngredientNotFoundException.class)
    ProblemDetail handleIngredientNotFound(IngredientNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No encontramos ese ingrediente.");
    }

    @ExceptionHandler(DiscontinuedIngredientException.class)
    ProblemDetail handleDiscontinued(DiscontinuedIngredientException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Ingrediente descontinuado: no se puede declarar disponible.");
    }
}
