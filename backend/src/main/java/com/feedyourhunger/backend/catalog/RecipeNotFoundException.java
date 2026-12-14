package com.feedyourhunger.backend.catalog;

public class RecipeNotFoundException extends RuntimeException {

    public RecipeNotFoundException(Long id) {
        super("Receta no encontrada: " + id);
    }
}
