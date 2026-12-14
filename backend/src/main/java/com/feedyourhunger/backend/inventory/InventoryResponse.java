package com.feedyourhunger.backend.inventory;

import java.util.List;

public record InventoryResponse(
        InventoryShopResponse comercio,
        List<InventoryItemResponse> ingredientes,
        long total,
        int pagina,
        int tamanoPagina) {
}
