package com.feedyourhunger.backend.offer;

import java.util.List;

public record OfferPageResponse(
        List<OfferCardResponse> ofertas,
        OfferSort orden,
        long total,
        int pagina,
        int tamanoPagina) {
}
