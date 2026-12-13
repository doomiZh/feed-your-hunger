package com.feedyourhunger.backend.shop;

public record ShopCreatedResponse(
        Long id,
        String nombre,
        String correo,
        String contrasenaGenerada) {
}
