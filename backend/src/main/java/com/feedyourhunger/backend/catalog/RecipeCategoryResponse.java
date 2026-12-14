package com.feedyourhunger.backend.catalog;

import java.util.List;

public record RecipeCategoryResponse(Long id, String nombre, List<CategoryOptionResponse> opciones) {
}
