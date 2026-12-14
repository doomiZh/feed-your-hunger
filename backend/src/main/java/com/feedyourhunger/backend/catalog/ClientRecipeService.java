package com.feedyourhunger.backend.catalog;

import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientRecipeService {

    private final ClientRecipeRepository clientRecipeRepository;

    public ClientRecipeService(ClientRecipeRepository clientRecipeRepository) {
        this.clientRecipeRepository = clientRecipeRepository;
    }

    @Transactional(readOnly = true)
    public ClientRecipeStatusResponse status(String email, Long recipeId) {
        Long clientId = findClientId(email);
        if (!clientRecipeRepository.existsRecipe(recipeId)) {
            throw new RecipeNotFoundException(recipeId);
        }
        return new ClientRecipeStatusResponse(
                clientRecipeRepository.findRating(clientId, recipeId).orElse(null),
                clientRecipeRepository.findCopyId(clientId, recipeId).orElse(null));
    }

    @Transactional
    public RecipeRatingResponse rate(String email, Long recipeId, RateRecipeRequest request) {
        Long clientId = findClientId(email);
        if (!clientRecipeRepository.lockRecipe(recipeId)) {
            throw new RecipeNotFoundException(recipeId);
        }
        clientRecipeRepository.saveRating(clientId, recipeId, request.puntuacion());
        return clientRecipeRepository.refreshAverage(recipeId, request.puntuacion());
    }

    @Transactional
    public SavedCopyResponse save(String email, Long recipeId) {
        Long clientId = findClientId(email);
        Optional<Long> created = clientRecipeRepository.insertCopy(clientId, recipeId);
        if (created.isPresent()) {
            clientRecipeRepository.copyIngredients(created.get(), recipeId);
            return new SavedCopyResponse(created.get(), true);
        }
        return clientRecipeRepository.findCopyId(clientId, recipeId)
                .map(copyId -> new SavedCopyResponse(copyId, false))
                .orElseThrow(() -> new RecipeNotFoundException(recipeId));
    }

    private Long findClientId(String email) {
        return clientRecipeRepository.findClientId(email)
                .orElseThrow(() -> new AccessDeniedException("La cuenta no es de cliente"));
    }
}
