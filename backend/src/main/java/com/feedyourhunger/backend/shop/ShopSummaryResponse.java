package com.feedyourhunger.backend.shop;

import java.time.Instant;

public record ShopSummaryResponse(
        Long id,
        String nombre,
        String direccion,
        ShopStatus estado,
        Instant fechaUltimaActualizacion,
        String logoUrl) {
}
