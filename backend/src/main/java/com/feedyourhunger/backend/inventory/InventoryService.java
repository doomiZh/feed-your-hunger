package com.feedyourhunger.backend.inventory;

import com.feedyourhunger.backend.auth.InvalidFieldException;
import com.feedyourhunger.backend.auth.ShopDeactivatedException;
import com.feedyourhunger.backend.shop.ShopStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    static final int PAGE_SIZE = 20;

    private static final String PRICE_REQUIRED = "Indica el precio para marcarlo como disponible";

    private final InventoryRepository inventoryRepository;

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public InventoryResponse list(String email, String buscar, boolean soloDisponibles, int pagina) {
        InventoryShop shop = findShop(email);
        int page = Math.max(pagina, 0);
        String pattern = toPattern(buscar);

        List<InventoryItemResponse> items = inventoryRepository.findItems(
                shop.id(), pattern, soloDisponibles, PAGE_SIZE, page * PAGE_SIZE);
        long total = inventoryRepository.countItems(shop.id(), pattern, soloDisponibles);

        return new InventoryResponse(
                new InventoryShopResponse(shop.name(), shop.status(), shop.lastUpdate()),
                items, total, page, PAGE_SIZE);
    }

    @Transactional
    public InventoryUpdatedResponse update(String email, Long ingredientId, UpdateInventoryRequest request) {
        InventoryShop shop = findShop(email);
        IngredientStatus status = inventoryRepository.findIngredientStatus(ingredientId)
                .orElseThrow(() -> new IngredientNotFoundException(ingredientId));

        if (request.disponible()) {
            if (status == IngredientStatus.DESCONTINUADO) {
                throw new DiscontinuedIngredientException(ingredientId);
            }
            if (request.precio() == null) {
                throw new InvalidFieldException("precio", PRICE_REQUIRED);
            }
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        inventoryRepository.save(shop.id(), ingredientId, request.disponible(), request.precio(), now);
        inventoryRepository.updateShopLastUpdate(shop.id(), now);

        InventoryItemResponse item = inventoryRepository.findItem(shop.id(), ingredientId)
                .orElseThrow(() -> new IngredientNotFoundException(ingredientId));
        return new InventoryUpdatedResponse(item, now);
    }

    private InventoryShop findShop(String email) {
        InventoryShop shop = inventoryRepository.findShopByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("La cuenta no tiene un comercio asociado"));
        if (shop.status() == ShopStatus.BAJA) {
            throw new ShopDeactivatedException();
        }
        return shop;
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
