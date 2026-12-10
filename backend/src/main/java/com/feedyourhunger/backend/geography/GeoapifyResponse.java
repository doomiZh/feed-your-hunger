package com.feedyourhunger.backend.geography;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
record GeoapifyResponse(List<GeoapifyResult> results) {
}
