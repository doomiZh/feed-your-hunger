package com.feedyourhunger.backend.offer;

import com.feedyourhunger.backend.auth.InvalidFieldException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OfferService {

    static final int PAGE_SIZE = 20;
    static final String INVALID_SORT = "Elige un orden válido";

    private final OfferRepository offerRepository;

    public OfferService(OfferRepository offerRepository) {
        this.offerRepository = offerRepository;
    }

    @Transactional(readOnly = true)
    public OfferPageResponse visibleOffers(OfferSearchParams params) {
        OfferSort sort = OfferSort.from(params.orden())
                .orElseThrow(() -> new InvalidFieldException("orden", INVALID_SORT));
        int page = params.page();
        List<OfferCardResponse> offers = offerRepository.findVisible(sort, PAGE_SIZE, page * PAGE_SIZE);
        long total = offerRepository.countVisible();
        return new OfferPageResponse(offers, sort, total, page, PAGE_SIZE);
    }

    @Transactional(readOnly = true)
    public OfferDetailResponse detail(Long id, String clientEmail) {
        OfferDetailResponse offer = offerRepository.findVisibleDetail(id)
                .orElseThrow(() -> new OfferNotFoundException(id));
        return offer.withRecipes(offerRepository.findRecommendedRecipes(offer.ingrediente().id(), clientEmail));
    }

    @Transactional
    public int expireOutdatedOffers() {
        return offerRepository.expireOutdated();
    }
}
