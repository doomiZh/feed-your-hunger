package com.feedyourhunger.backend.geography;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GeographyService {

    private final CountryRepository countryRepository;
    private final MunicipalityRepository municipalityRepository;

    public GeographyService(CountryRepository countryRepository,
                            MunicipalityRepository municipalityRepository) {
        this.countryRepository = countryRepository;
        this.municipalityRepository = municipalityRepository;
    }

    @Transactional(readOnly = true)
    public List<CountryResponse> listCountries() {
        return countryRepository.findAllByOrderByNameAsc().stream()
                .map(country -> new CountryResponse(country.getCode(), country.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MunicipalityResponse> listMunicipalities(String countryCode) {
        String code = normalizeCountryCode(countryCode);
        if (code == null) {
            return List.of();
        }
        return municipalityRepository.findByCountryCodeOrderByNameAsc(code).stream()
                .map(municipality -> new MunicipalityResponse(municipality.getId(), municipality.getName()))
                .toList();
    }

    private String normalizeCountryCode(String countryCode) {
        if (countryCode == null) {
            return null;
        }
        String code = countryCode.strip().toUpperCase(Locale.ROOT);
        return code.matches("[A-Z]{2}") ? code : null;
    }
}
