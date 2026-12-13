package com.feedyourhunger.backend.support;

import com.feedyourhunger.backend.geography.AddressNotFoundException;
import com.feedyourhunger.backend.geography.GeocodedAddress;
import com.feedyourhunger.backend.geography.GeocodingClient;
import org.springframework.web.client.RestClient;

public class FakeGeocodingClient extends GeocodingClient {

    public static final double LATITUDE = 41.6488;
    public static final double LONGITUDE = -0.8891;
    public static final String UNKNOWN_ADDRESS = "C/ Inventada 999, Zaragoza";

    public FakeGeocodingClient() {
        super(RestClient.builder(), "clave-de-prueba");
    }

    @Override
    public GeocodedAddress geocode(String address) {
        if (UNKNOWN_ADDRESS.equals(address)) {
            throw new AddressNotFoundException(address);
        }
        return new GeocodedAddress(LATITUDE, LONGITUDE);
    }
}
