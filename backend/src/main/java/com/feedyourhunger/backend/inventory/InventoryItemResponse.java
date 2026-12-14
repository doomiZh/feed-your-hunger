package com.feedyourhunger.backend.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InventoryItemResponse(
        Long id,
        String nombre,
        SaleUnit unidad,
        IngredientStatus estado,
        boolean disponible,
        BigDecimal precio,
        Instant fechaActualizacion,
        LocalDate ofertaVigenteHasta) {
}
