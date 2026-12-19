package com.feedyourhunger.backend.offer;

import java.util.Arrays;
import java.util.Optional;

public enum OfferSort {
    TERMINA_ANTES("o.fecha_fin, o.precio_ofertado, o.id"),
    PRECIO_DESC("o.precio_ofertado DESC, o.fecha_fin, o.id"),
    PRECIO_ASC("o.precio_ofertado, o.fecha_fin, o.id");

    private final String orderBy;

    OfferSort(String orderBy) {
        this.orderBy = orderBy;
    }

    public String orderBy() {
        return orderBy;
    }

    public static Optional<OfferSort> from(String value) {
        if (value == null || value.isBlank()) {
            return Optional.of(TERMINA_ANTES);
        }
        return Arrays.stream(values())
                .filter(sort -> sort.name().equalsIgnoreCase(value.strip()))
                .findFirst();
    }
}
