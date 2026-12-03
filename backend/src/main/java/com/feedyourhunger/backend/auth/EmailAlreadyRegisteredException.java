package com.feedyourhunger.backend.auth;

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("El correo ya está registrado");
    }
}
