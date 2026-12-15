package com.feedyourhunger.backend.ingredientmap;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

record NearbyAvailability(
        long comercioId,
        String nombre,
        String direccion,
        String logoUrl,
        double latitud,
        double longitud,
        double distanciaMetros,
        OffsetDateTime fechaUltimaActualizacion,
        long ingredienteId,
        BigDecimal precio) {
}
