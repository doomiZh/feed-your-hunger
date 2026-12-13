package com.feedyourhunger.backend.shop;

public class ShopEmailAlreadyUsedException extends RuntimeException {

    public ShopEmailAlreadyUsedException(Throwable cause) {
        super("Ya existe una cuenta con ese correo", cause);
    }
}
