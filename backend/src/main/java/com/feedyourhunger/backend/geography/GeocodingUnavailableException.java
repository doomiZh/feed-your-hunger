package com.feedyourhunger.backend.geography;

public class GeocodingUnavailableException extends RuntimeException {

    public GeocodingUnavailableException(Throwable cause) {
        super("No se pudo consultar el servicio de geocodificación", cause);
    }
}
