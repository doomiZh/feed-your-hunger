package com.feedyourhunger.backend.ingredientmap;

import com.feedyourhunger.backend.geography.AddressVerificationRequest;
import com.feedyourhunger.backend.geography.GeocodedAddress;
import com.feedyourhunger.backend.geography.GeocodingClient;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LocationSearchController {

    private final GeocodingClient geocodingClient;

    public LocationSearchController(GeocodingClient geocodingClient) {
        this.geocodingClient = geocodingClient;
    }

    @PostMapping("/api/v1/locations/search")
    public MapLocationResponse search(@Valid @RequestBody AddressVerificationRequest request) {
        GeocodedAddress address = geocodingClient.geocode(request.direccion());
        return new MapLocationResponse(address.latitude(), address.longitude());
    }
}
