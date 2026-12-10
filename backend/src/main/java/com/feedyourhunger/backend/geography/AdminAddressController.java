package com.feedyourhunger.backend.geography;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/addresses")
public class AdminAddressController {

    private final GeocodingClient geocodingClient;

    public AdminAddressController(GeocodingClient geocodingClient) {
        this.geocodingClient = geocodingClient;
    }

    @PostMapping("/verification")
    public AddressVerificationResponse verify(@Valid @RequestBody AddressVerificationRequest request) {
        GeocodedAddress address = geocodingClient.geocode(request.direccion());
        return new AddressVerificationResponse(address.latitude(), address.longitude());
    }
}
