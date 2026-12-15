package com.feedyourhunger.backend.ingredientmap;

import com.feedyourhunger.backend.inventory.SaleUnit;
import java.math.BigDecimal;

public record ShopPriceResponse(long ingredienteId, String nombre, BigDecimal precio, SaleUnit unidadVenta) {
}
