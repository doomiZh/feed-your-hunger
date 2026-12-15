package com.feedyourhunger.backend.ingredientmap;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ClientResidenceController {

    private final IngredientMapService ingredientMapService;

    public ClientResidenceController(IngredientMapService ingredientMapService) {
        this.ingredientMapService = ingredientMapService;
    }

    @GetMapping("/api/v1/client/residence")
    public ResponseEntity<ResidenceLocationResponse> residence(Authentication authentication) {
        return ingredientMapService.clientResidence(authentication.getName())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
