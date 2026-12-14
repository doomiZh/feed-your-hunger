package com.feedyourhunger.backend.inventory;

import com.feedyourhunger.backend.shop.ShopStatus;
import java.time.Instant;

public record InventoryShop(Long id, String name, ShopStatus status, Instant lastUpdate) {
}
