package com.feedyourhunger.backend.catalog;

import java.util.List;

public record RecipePageResponse(
        List<RecipeCardResponse> recetas,
        long total,
        int pagina,
        int tamanoPagina) {
}
