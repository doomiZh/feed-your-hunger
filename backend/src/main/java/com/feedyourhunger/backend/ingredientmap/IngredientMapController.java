package com.feedyourhunger.backend.ingredientmap;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IngredientMapController {

    private final IngredientMapService ingredientMapService;

    public IngredientMapController(IngredientMapService ingredientMapService) {
        this.ingredientMapService = ingredientMapService;
    }

    @GetMapping("/api/v1/recipes/{id}/shops")
    public IngredientMapResponse nearbyShops(@PathVariable Long id, @Valid @ModelAttribute IngredientMapParams params) {
        return ingredientMapService.nearbyShops(id, params);
    }
}
