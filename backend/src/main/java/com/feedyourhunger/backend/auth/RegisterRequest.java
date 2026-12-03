package com.feedyourhunger.backend.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record RegisterRequest(
        @NotBlank(message = "Escribe tu nombre.")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
        String nombre,

        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "Escribe un correo válido.")
        @Size(max = 254, message = "El correo no puede superar los 254 caracteres.")
        String correo,

        @ValidPassword
        String contrasena,

        @Pattern(regexp = "[A-Z]{2}", message = "Selecciona un país de la lista.")
        String nacionalidadPais,

        @Pattern(regexp = "[A-Z]{2}", message = "Selecciona un país de la lista.")
        String residenciaPais,

        @Positive(message = "Selecciona un municipio de la lista.")
        Long residenciaMunicipioId,

        @AssertTrue(message = "Debes aceptar el tratamiento de tus datos para crear la cuenta.")
        boolean consentimiento) {

    public RegisterRequest {
        nombre = blankToNull(nombre);
        correo = correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
        nacionalidadPais = upperCaseOrNull(nacionalidadPais);
        residenciaPais = upperCaseOrNull(residenciaPais);
    }

    @Override
    public String toString() {
        return "RegisterRequest[correo=" + correo + "]";
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    private static String upperCaseOrNull(String value) {
        String stripped = blankToNull(value);
        return stripped == null ? null : stripped.toUpperCase(Locale.ROOT);
    }
}
