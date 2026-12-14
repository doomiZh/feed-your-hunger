package com.feedyourhunger.backend.inventory;

public class IngredientNotFoundException extends RuntimeException {

    public IngredientNotFoundException(Long id) {
        super("No existe el ingrediente con id " + id);
    }
}
