package com.feedyourhunger.backend.inventory;

public class DiscontinuedIngredientException extends RuntimeException {

    public DiscontinuedIngredientException(Long id) {
        super("El ingrediente " + id + " está descontinuado");
    }
}
