package com.feedyourhunger.backend.ingredientmap;

import com.feedyourhunger.backend.inventory.IngredientStatus;
import com.feedyourhunger.backend.inventory.SaleUnit;
import java.util.List;

public record MapIngredientResponse(
        long id,
        String nombre,
        IngredientStatus estado,
        SaleUnit unidadVenta,
        List<IngredientOfferResponse> comercios) {
}
