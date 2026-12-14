package com.feedyourhunger.backend.catalog;

import com.feedyourhunger.backend.geography.CountryResponse;

public record ClientOriginResponse(CountryResponse residencia, CountryResponse nacionalidad) {
}
