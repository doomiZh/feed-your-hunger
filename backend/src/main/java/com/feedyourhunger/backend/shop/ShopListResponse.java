package com.feedyourhunger.backend.shop;

import java.util.List;

public record ShopListResponse(
        List<ShopSummaryResponse> comercios,
        long activosYSuspendidos,
        long dadosDeBaja) {
}
