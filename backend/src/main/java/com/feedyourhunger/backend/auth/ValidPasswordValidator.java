package com.feedyourhunger.backend.auth;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class ValidPasswordValidator implements ConstraintValidator<ValidPassword, String> {

    static final int MIN_LENGTH = 10;
    static final int MAX_BYTES = 72;

    private final CommonPasswords commonPasswords;

    public ValidPasswordValidator(CommonPasswords commonPasswords) {
        this.commonPasswords = commonPasswords;
    }

    static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null || password.isEmpty()) {
            return reject(context, "Escribe una contraseña.");
        }
        if (password.length() < MIN_LENGTH) {
            return reject(context,
                    "Te falta: al menos " + MIN_LENGTH + " caracteres (tienes " + password.length() + ").");
        }
        if (isTooLong(password)) {
            return reject(context, "La contraseña no puede superar los " + MAX_BYTES + " caracteres.");
        }
        if (commonPasswords.contains(password.toLowerCase(Locale.ROOT))) {
            return reject(context, "Esta contraseña es demasiado común. Elige otra.");
        }
        return true;
    }

    private boolean reject(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }
}
