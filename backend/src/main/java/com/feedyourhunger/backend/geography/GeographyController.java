package com.feedyourhunger.backend.geography;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/countries")
public class GeographyController {

    private final GeographyService geographyService;

    public GeographyController(GeographyService geographyService) {
        this.geographyService = geographyService;
    }

    @GetMapping
    public List<CountryResponse> countries() {
        return geographyService.listCountries();
    }

    @GetMapping("/{codigo}/municipalities")
    public List<MunicipalityResponse> municipalities(@PathVariable("codigo") String codigo) {
        return geographyService.listMunicipalities(codigo);
    }
}
