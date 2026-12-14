package com.feedyourhunger.backend.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RateRecipeRequest(
        @NotNull(message = "Elige una puntuación de 1 a 5")
        @Min(value = 1, message = "Elige una puntuación de 1 a 5")
        @Max(value = 5, message = "Elige una puntuación de 1 a 5")
        Integer puntuacion) {
}
