package com.feedyourhunger.backend.ingredientmap;

import com.feedyourhunger.backend.inventory.IngredientStatus;
import com.feedyourhunger.backend.inventory.SaleUnit;

record MapIngredient(long id, String nombre, IngredientStatus estado, SaleUnit unidadVenta) {
}
