package com.feedyourhunger.backend.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

record RecipeFilter(
        String pattern,
        Map<Long, List<SelectedOption>> optionsByCategory,
        Continent continent,
        List<String> countryCodes,
        Long municipalityId,
        Integer minRating,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Integer maxTime) {

    boolean hasOrigin() {
        return continent != null || !countryCodes.isEmpty() || municipalityId != null;
    }

    boolean hasPrice() {
        return minPrice != null || maxPrice != null;
    }
}
