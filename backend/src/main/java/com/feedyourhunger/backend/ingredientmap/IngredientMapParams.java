package com.feedyourhunger.backend.ingredientmap;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record IngredientMapParams(
        @NotNull(message = "Indica la latitud")
        @DecimalMin(value = "-90", message = "La latitud va de -90 a 90")
        @DecimalMax(value = "90", message = "La latitud va de -90 a 90")
        Double latitud,
        @NotNull(message = "Indica la longitud")
        @DecimalMin(value = "-180", message = "La longitud va de -180 a 180")
        @DecimalMax(value = "180", message = "La longitud va de -180 a 180")
        Double longitud,
        Integer radioKm) {
}
