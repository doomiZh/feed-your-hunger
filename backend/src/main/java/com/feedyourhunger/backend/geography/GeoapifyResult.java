package com.feedyourhunger.backend.geography;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
record GeoapifyResult(Double lat, Double lon) {
}
