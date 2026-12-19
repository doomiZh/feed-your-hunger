package com.feedyourhunger.backend.offer;

import jakarta.validation.constraints.Min;

public record OfferSearchParams(
        String orden,
        @Min(value = 0, message = "La página no puede ser negativa")
        Integer pagina) {

    public int page() {
        return pagina == null ? 0 : pagina;
    }
}
