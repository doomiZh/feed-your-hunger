package com.feedyourhunger.backend.catalog;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recipes")
public class RecipeController {

    private final CatalogService catalogService;
    private final RecipeDetailService recipeDetailService;

    public RecipeController(CatalogService catalogService, RecipeDetailService recipeDetailService) {
        this.catalogService = catalogService;
        this.recipeDetailService = recipeDetailService;
    }

    @GetMapping
    public RecipePageResponse search(@Valid @ModelAttribute RecipeSearchParams params) {
        return catalogService.search(params);
    }

    @GetMapping("/countries")
    public List<RecipeCountryResponse> countries() {
        return catalogService.countriesWithRecipes();
    }

    @GetMapping("/{id}")
    public RecipeDetailResponse detail(@PathVariable Long id) {
        return recipeDetailService.detail(id);
    }
}
