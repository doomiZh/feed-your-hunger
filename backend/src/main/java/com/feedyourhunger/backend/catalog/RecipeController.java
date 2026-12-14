package com.feedyourhunger.backend.catalog;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recipes")
public class RecipeController {

    private final CatalogService catalogService;

    public RecipeController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public RecipePageResponse search(@Valid @ModelAttribute RecipeSearchParams params) {
        return catalogService.search(params);
    }

    @GetMapping("/countries")
    public List<RecipeCountryResponse> countries() {
        return catalogService.countriesWithRecipes();
    }
}
