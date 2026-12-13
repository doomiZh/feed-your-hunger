package com.feedyourhunger.backend.shop;

public class ShopNotFoundException extends RuntimeException {

    public ShopNotFoundException(Long id) {
        super("No existe el comercio con id " + id);
    }
}
