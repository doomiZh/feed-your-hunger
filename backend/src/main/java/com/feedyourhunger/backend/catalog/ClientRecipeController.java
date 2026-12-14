package com.feedyourhunger.backend.catalog;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/client/recipes/{id}")
public class ClientRecipeController {

    private final ClientRecipeService clientRecipeService;

    public ClientRecipeController(ClientRecipeService clientRecipeService) {
        this.clientRecipeService = clientRecipeService;
    }

    @GetMapping
    public ClientRecipeStatusResponse status(Authentication authentication, @PathVariable Long id) {
        return clientRecipeService.status(authentication.getName(), id);
    }

    @PutMapping("/rating")
    public RecipeRatingResponse rate(Authentication authentication,
                                     @PathVariable Long id,
                                     @Valid @RequestBody RateRecipeRequest request) {
        return clientRecipeService.rate(authentication.getName(), id, request);
    }

    @PostMapping("/copy")
    public ResponseEntity<SavedCopyResponse> save(Authentication authentication, @PathVariable Long id) {
        SavedCopyResponse copy = clientRecipeService.save(authentication.getName(), id);
        return ResponseEntity.status(copy.creada() ? HttpStatus.CREATED : HttpStatus.OK).body(copy);
    }
}
