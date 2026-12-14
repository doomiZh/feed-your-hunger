package com.feedyourhunger.backend.catalog;

import java.math.BigDecimal;

public record RecipeRatingResponse(int puntuacion, BigDecimal valoracionPromedio, int numeroValoraciones) {
}
