package com.feedyourhunger.backend.shop;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateShopRequest(
        @NotBlank(message = "Escribe el nombre del comercio.")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres.")
        String nombre,

        @NotBlank(message = "Escribe la dirección.")
        @Size(max = 255, message = "La dirección no puede superar los 255 caracteres.")
        String direccion) {

    public UpdateShopRequest {
        nombre = normalize(nombre);
        direccion = normalize(direccion);
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
