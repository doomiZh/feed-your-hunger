package com.feedyourhunger.backend.offer;

import com.feedyourhunger.backend.inventory.SaleUnit;
import java.math.BigDecimal;
import java.time.LocalDate;

public record OfferCardResponse(
        long id,
        OfferIngredientResponse ingrediente,
        BigDecimal precioOfertado,
        SaleUnit unidadVenta,
        LocalDate fechaFin,
        String imagenUrl,
        OfferShopResponse comercio) {
}
