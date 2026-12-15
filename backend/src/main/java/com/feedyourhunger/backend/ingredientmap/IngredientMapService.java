package com.feedyourhunger.backend.ingredientmap;

import com.feedyourhunger.backend.auth.InvalidFieldException;
import com.feedyourhunger.backend.catalog.RecipeNotFoundException;
import com.feedyourhunger.backend.inventory.IngredientStatus;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IngredientMapService {

    private static final int METERS_PER_KM = 1000;

    private final IngredientMapRepository repository;
    private final MapSettings settings;

    public IngredientMapService(IngredientMapRepository repository, MapSettings settings) {
        this.repository = repository;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public IngredientMapResponse nearbyShops(long recipeId, IngredientMapParams params) {
        int radiusKm = resolveRadius(params.radioKm());
        MapRecipeResponse recipe = repository.findRecipe(recipeId)
                .orElseThrow(() -> new RecipeNotFoundException(recipeId));
        List<MapIngredient> ingredients = repository.findIngredients(recipeId);
        List<NearbyAvailability> rows = repository.findNearbyAvailability(
                recipeId, params.latitud(), params.longitud(), radiusKm * METERS_PER_KM);

        Map<Long, Integer> ingredientOrder = new HashMap<>();
        Map<Long, MapIngredient> ingredientsById = new HashMap<>();
        for (int i = 0; i < ingredients.size(); i++) {
            ingredientOrder.put(ingredients.get(i).id(), i);
            ingredientsById.put(ingredients.get(i).id(), ingredients.get(i));
        }

        Map<Long, List<NearbyAvailability>> rowsByShop = rows.stream()
                .collect(Collectors.groupingBy(NearbyAvailability::comercioId, LinkedHashMap::new,
                        Collectors.toList()));

        int locatable = (int) ingredients.stream()
                .filter(ingredient -> ingredient.estado() == IngredientStatus.ACTIVO)
                .count();

        List<MapShopResponse> shops = new ArrayList<>();
        int number = 1;
        for (List<NearbyAvailability> shopRows : rowsByShop.values()) {
            NearbyAvailability first = shopRows.get(0);
            List<ShopPriceResponse> prices = shopRows.stream()
                    .sorted(Comparator.comparing(row -> ingredientOrder.get(row.ingredienteId())))
                    .map(row -> {
                        MapIngredient ingredient = ingredientsById.get(row.ingredienteId());
                        return new ShopPriceResponse(ingredient.id(), ingredient.nombre(), row.precio(),
                                ingredient.unidadVenta());
                    })
                    .toList();
            shops.add(new MapShopResponse(
                    first.comercioId(),
                    number++,
                    first.nombre(),
                    first.direccion(),
                    first.logoUrl(),
                    first.latitud(),
                    first.longitud(),
                    (int) Math.round(first.distanciaMetros()),
                    first.fechaUltimaActualizacion(),
                    locatable > 0 && prices.size() == locatable,
                    prices));
        }

        Map<Long, List<IngredientOfferResponse>> offersByIngredient = new HashMap<>();
        for (MapShopResponse shop : shops) {
            for (ShopPriceResponse price : shop.precios()) {
                offersByIngredient.computeIfAbsent(price.ingredienteId(), id -> new ArrayList<>())
                        .add(new IngredientOfferResponse(shop.id(), price.precio()));
            }
        }

        List<MapIngredientResponse> ingredientResponses = ingredients.stream()
                .map(ingredient -> new MapIngredientResponse(
                        ingredient.id(),
                        ingredient.nombre(),
                        ingredient.estado(),
                        ingredient.unidadVenta(),
                        offersByIngredient.getOrDefault(ingredient.id(), List.of()).stream()
                                .sorted(Comparator.comparing(IngredientOfferResponse::precio))
                                .toList()))
                .toList();

        int located = (int) ingredientResponses.stream()
                .filter(ingredient -> !ingredient.comercios().isEmpty())
                .count();
        int completeShops = (int) shops.stream().filter(MapShopResponse::reuneTodos).count();

        return new IngredientMapResponse(
                recipe,
                new MapLocationResponse(params.latitud(), params.longitud()),
                radiusKm,
                settings.radiosKm(),
                locatable,
                located,
                completeShops,
                ingredientResponses,
                shops);
    }

    @Transactional(readOnly = true)
    public Optional<ResidenceLocationResponse> clientResidence(String email) {
        return repository.findClientResidence(email);
    }

    private int resolveRadius(Integer requested) {
        if (requested == null) {
            return settings.radioPorDefectoKm();
        }
        if (!settings.radiosKm().contains(requested)) {
            throw new InvalidFieldException("radioKm", "Elige un radio de " + radiusOptionsText());
        }
        return requested;
    }

    private String radiusOptionsText() {
        List<String> values = settings.radiosKm().stream().map(String::valueOf).toList();
        if (values.size() == 1) {
            return values.get(0) + " km";
        }
        return String.join(", ", values.subList(0, values.size() - 1)) + " o " + values.get(values.size() - 1)
                + " km";
    }
}
