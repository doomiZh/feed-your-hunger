package com.feedyourhunger.backend.offer;

import com.feedyourhunger.backend.catalog.RecipeCardResponse;
import com.feedyourhunger.backend.inventory.SaleUnit;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OfferDetailResponse(
        long id,
        OfferIngredientResponse ingrediente,
        BigDecimal precioOfertado,
        SaleUnit unidadVenta,
        LocalDate fechaFin,
        String imagenUrl,
        OfferShopDetailResponse comercio,
        List<RecipeCardResponse> recetas) {

    OfferDetailResponse withRecipes(List<RecipeCardResponse> recipes) {
        return new OfferDetailResponse(id, ingrediente, precioOfertado, unidadVenta, fechaFin, imagenUrl, comercio,
                recipes);
    }
}
