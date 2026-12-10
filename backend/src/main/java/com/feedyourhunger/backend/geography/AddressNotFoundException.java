package com.feedyourhunger.backend.geography;

public class AddressNotFoundException extends RuntimeException {

    public AddressNotFoundException(String address) {
        super("No se encontró la dirección: " + address);
    }
}
