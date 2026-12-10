package com.feedyourhunger.backend.geography;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressVerificationRequest(
        @NotBlank(message = "Escribe la dirección.")
        @Size(max = 255, message = "La dirección no puede superar los 255 caracteres.")
        String direccion) {

    public AddressVerificationRequest {
        direccion = direccion == null ? null : direccion.strip();
    }
}
