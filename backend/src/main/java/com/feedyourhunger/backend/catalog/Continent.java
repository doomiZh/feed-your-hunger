package com.feedyourhunger.backend.catalog;

import java.util.Arrays;

public enum Continent {
    AFRICA("AFRICA"),
    AMERICA_DEL_NORTE("AMERICA DEL NORTE"),
    AMERICA_CENTRAL("AMERICA CENTRAL"),
    AMERICA_DEL_SUR("AMERICA DEL SUR"),
    ASIA("ASIA"),
    EUROPA("EUROPA"),
    OCEANIA("OCEANIA");

    private final String databaseValue;

    Continent(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String databaseValue() {
        return databaseValue;
    }

    public static Continent fromDatabase(String value) {
        return Arrays.stream(values())
                .filter(continent -> continent.databaseValue.equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Continente desconocido: " + value));
    }
}
