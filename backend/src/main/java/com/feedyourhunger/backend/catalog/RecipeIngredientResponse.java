package com.feedyourhunger.backend.catalog;

import com.feedyourhunger.backend.inventory.IngredientStatus;
import java.math.BigDecimal;

public record RecipeIngredientResponse(
        Long id,
        String nombre,
        BigDecimal cantidad,
        RecipeUnit unidad,
        IngredientStatus estado) {
}
