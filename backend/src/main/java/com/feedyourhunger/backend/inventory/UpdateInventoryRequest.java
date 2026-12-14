package com.feedyourhunger.backend.inventory;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateInventoryRequest(
        @NotNull(message = "Indica si el ingrediente está disponible.")
        Boolean disponible,

        @DecimalMin(value = "0", message = "El precio no puede ser negativo.")
        @Digits(integer = 6, fraction = 2, message = "Escribe un precio con dos decimales como máximo.")
        BigDecimal precio) {
}
