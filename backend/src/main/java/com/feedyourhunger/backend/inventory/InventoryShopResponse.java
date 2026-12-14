package com.feedyourhunger.backend.inventory;

import com.feedyourhunger.backend.shop.ShopStatus;
import java.time.Instant;

public record InventoryShopResponse(String nombre, ShopStatus estado, Instant fechaUltimaActualizacion) {
}
