package com.feedyourhunger.backend.inventory;

import java.time.Instant;

public record InventoryUpdatedResponse(InventoryItemResponse ingrediente, Instant fechaUltimaActualizacion) {
}
