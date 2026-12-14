package com.feedyourhunger.backend.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.util.List;

public record RecipeSearchParams(
        String buscar,
        List<Long> opcion,
        Continent continente,
        List<String> pais,
        Long municipio,
        @Min(value = 1, message = "La valoración mínima va de 1 a 5")
        @Max(value = 5, message = "La valoración mínima va de 1 a 5")
        Integer valoracionMin,
        @DecimalMin(value = "0", message = "El precio no puede ser negativo")
        BigDecimal precioMin,
        @DecimalMin(value = "0", message = "El precio no puede ser negativo")
        BigDecimal precioMax,
        @Min(value = 1, message = "El tiempo máximo debe ser mayor que 0")
        Integer tiempoMax,
        RecipeSort orden,
        @Min(value = 0, message = "La página no puede ser negativa")
        Integer pagina) {

    public List<Long> optionIds() {
        return opcion == null ? List.of() : opcion;
    }

    public List<String> countryCodes() {
        return pais == null ? List.of() : pais.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.strip().toUpperCase())
                .distinct()
                .toList();
    }

    public int page() {
        return pagina == null ? 0 : pagina;
    }
}
