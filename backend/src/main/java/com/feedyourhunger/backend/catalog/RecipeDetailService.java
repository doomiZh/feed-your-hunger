package com.feedyourhunger.backend.catalog;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecipeDetailService {

    private final RecipeDetailRepository recipeDetailRepository;

    public RecipeDetailService(RecipeDetailRepository recipeDetailRepository) {
        this.recipeDetailRepository = recipeDetailRepository;
    }

    @Transactional(readOnly = true)
    public RecipeDetailResponse detail(Long id) {
        RecipeSummary recipe = recipeDetailRepository.findRecipe(id)
                .orElseThrow(() -> new RecipeNotFoundException(id));
        return new RecipeDetailResponse(
                recipe.id(),
                recipe.nombre(),
                recipe.descripcionCorta(),
                recipe.imagenUrl(),
                recipe.raciones(),
                recipe.tiempoPreparacionMin(),
                recipe.procedimiento(),
                recipe.pais(),
                recipe.municipio(),
                recipe.valoracionPromedio(),
                recipe.numeroValoraciones(),
                recipe.costoEstimado(),
                recipeDetailRepository.findIngredients(id),
                recipeDetailRepository.findCategories(id),
                recipeDetailRepository.findSimilar(id));
    }
}
