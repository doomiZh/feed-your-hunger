package com.feedyourhunger.backend.catalog;

import com.feedyourhunger.backend.geography.CountryResponse;
import com.feedyourhunger.backend.geography.MunicipalityResponse;
import java.math.BigDecimal;

record RecipeSummary(
        Long id,
        String nombre,
        String descripcionCorta,
        String imagenUrl,
        Integer raciones,
        Integer tiempoPreparacionMin,
        String procedimiento,
        CountryResponse pais,
        MunicipalityResponse municipio,
        BigDecimal valoracionPromedio,
        int numeroValoraciones,
        BigDecimal costoEstimado) {
}
