package com.feedyourhunger.backend.geography;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MunicipalityRepository extends JpaRepository<Municipality, Long> {

    boolean existsByIdAndCountryCode(Long id, String countryCode);

    List<Municipality> findByCountryCodeOrderByNameAsc(String countryCode);
}
