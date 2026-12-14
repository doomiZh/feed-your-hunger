package com.feedyourhunger.backend.catalog;

import java.util.List;

public record CategoryResponse(
        Long id,
        String nombre,
        FilterCombination combinacion,
        List<CategoryOptionResponse> opciones) {
}
