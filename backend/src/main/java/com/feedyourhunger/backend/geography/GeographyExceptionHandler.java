package com.feedyourhunger.backend.geography;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GeographyExceptionHandler {

    private static final String ADDRESS_NOT_FOUND =
            "No encontramos esa dirección. Revísala e inténtalo de nuevo.";
    private static final String GEOCODING_UNAVAILABLE =
            "No se pudo comprobar la dirección. Inténtalo de nuevo.";

    @ExceptionHandler(AddressNotFoundException.class)
    ProblemDetail handleAddressNotFound(AddressNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ADDRESS_NOT_FOUND);
        problem.setProperty("errores", Map.of("direccion", ADDRESS_NOT_FOUND));
        return problem;
    }

    @ExceptionHandler(GeocodingUnavailableException.class)
    ProblemDetail handleGeocodingUnavailable(GeocodingUnavailableException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, GEOCODING_UNAVAILABLE);
    }
}
