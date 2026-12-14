package com.feedyourhunger.backend.catalog;

import com.feedyourhunger.backend.geography.CountryResponse;
import java.math.BigDecimal;

public record RecipeCardResponse(
        Long id,
        String nombre,
        String descripcionCorta,
        String imagenUrl,
        Integer tiempoPreparacionMin,
        BigDecimal valoracionPromedio,
        int numeroValoraciones,
        BigDecimal costoEstimado,
        CountryResponse pais) {
}
