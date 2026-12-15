package com.feedyourhunger.backend.ingredientmap;

import java.util.List;

public record IngredientMapResponse(
        MapRecipeResponse receta,
        MapLocationResponse ubicacion,
        int radioKm,
        List<Integer> radiosKm,
        int ingredientesLocalizables,
        int ingredientesLocalizados,
        int comerciosCompletos,
        List<MapIngredientResponse> ingredientes,
        List<MapShopResponse> comercios) {
}
