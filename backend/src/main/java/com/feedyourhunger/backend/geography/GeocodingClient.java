package com.feedyourhunger.backend.geography;

import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GeocodingClient {

    private static final String BASE_URL = "https://api.geoapify.com";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final RestClient restClient;
    private final String apiKey;

    public GeocodingClient(RestClient.Builder builder,
                           @Value("${app.geoapify.api-key}") String apiKey) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(TIMEOUT);
        requestFactory.setReadTimeout(TIMEOUT);
        this.restClient = builder.baseUrl(BASE_URL).requestFactory(requestFactory).build();
        this.apiKey = apiKey;
    }

    public GeocodedAddress geocode(String address) {
        GeoapifyResponse response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/geocode/search")
                            .queryParam("text", address)
                            .queryParam("format", "json")
                            .queryParam("limit", 1)
                            .queryParam("lang", "es")
                            .queryParam("apiKey", apiKey)
                            .build())
                    .retrieve()
                    .body(GeoapifyResponse.class);
        } catch (RestClientException exception) {
            throw new GeocodingUnavailableException(exception);
        }

        List<GeoapifyResult> results = response == null ? null : response.results();
        if (results == null || results.isEmpty()) {
            throw new AddressNotFoundException(address);
        }

        GeoapifyResult first = results.get(0);
        if (first.lat() == null || first.lon() == null) {
            throw new AddressNotFoundException(address);
        }
        return new GeocodedAddress(first.lat(), first.lon());
    }
}
