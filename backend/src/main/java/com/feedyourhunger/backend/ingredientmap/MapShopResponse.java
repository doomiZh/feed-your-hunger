package com.feedyourhunger.backend.ingredientmap;

import java.time.OffsetDateTime;
import java.util.List;

public record MapShopResponse(
        long id,
        int numero,
        String nombre,
        String direccion,
        String logoUrl,
        double latitud,
        double longitud,
        int distanciaMetros,
        OffsetDateTime fechaUltimaActualizacion,
        boolean reuneTodos,
        List<ShopPriceResponse> precios) {
}
