package com.feedyourhunger.backend.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    static final int PAGE_SIZE = 50;

    private final CatalogRepository catalogRepository;

    public CatalogService(CatalogRepository catalogRepository) {
        this.catalogRepository = catalogRepository;
    }

    @Transactional(readOnly = true)
    public RecipePageResponse search(RecipeSearchParams params) {
        int page = params.page();
        RecipeFilter filter = new RecipeFilter(
                toPattern(params.buscar()),
                groupByCategory(catalogRepository.findOptions(params.optionIds())),
                params.continente(),
                params.countryCodes(),
                params.municipio(),
                params.valoracionMin(),
                params.precioMin(),
                params.precioMax(),
                params.tiempoMax());

        List<RecipeCardResponse> recipes = catalogRepository.findRecipes(filter, PAGE_SIZE, page * PAGE_SIZE);
        long total = catalogRepository.countRecipes(filter);
        return new RecipePageResponse(recipes, total, page, PAGE_SIZE);
    }

    @Transactional(readOnly = true)
    public List<RecipeCountryResponse> countriesWithRecipes() {
        return catalogRepository.findCountriesWithRecipes();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> categories() {
        return catalogRepository.findCategories();
    }

    @Transactional(readOnly = true)
    public ClientOriginResponse clientOrigin(String email) {
        return catalogRepository.findClientOrigin(email)
                .orElse(new ClientOriginResponse(null, null));
    }

    private static Map<Long, List<SelectedOption>> groupByCategory(List<SelectedOption> options) {
        return options.stream()
                .collect(Collectors.groupingBy(SelectedOption::categoryId, LinkedHashMap::new, Collectors.toList()));
    }

    private static String toPattern(String search) {
        if (search == null || search.isBlank()) {
            return "%";
        }
        String escaped = search.strip()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
