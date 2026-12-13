package com.feedyourhunger.backend.shop;

import java.time.Instant;

public record ShopDetailResponse(
        Long id,
        String correo,
        String nombre,
        String direccion,
        ShopStatus estado,
        String logoUrl,
        Instant fechaUltimaActualizacion,
        Double latitud,
        Double longitud) {
}
