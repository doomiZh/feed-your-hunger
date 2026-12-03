package com.feedyourhunger.backend.auth;

import com.feedyourhunger.backend.account.Client;
import com.feedyourhunger.backend.account.ClientRepository;
import com.feedyourhunger.backend.account.Role;
import com.feedyourhunger.backend.account.UserAccount;
import com.feedyourhunger.backend.account.UserAccountRepository;
import com.feedyourhunger.backend.geography.CountryRepository;
import com.feedyourhunger.backend.geography.MunicipalityRepository;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private static final String UNKNOWN_COUNTRY = "Selecciona un país de la lista.";
    private static final String UNKNOWN_MUNICIPALITY = "Selecciona un municipio de la lista.";
    private static final String MUNICIPALITY_WITHOUT_COUNTRY = "Elige primero el país de residencia.";

    private final UserAccountRepository accounts;
    private final ClientRepository clients;
    private final CountryRepository countries;
    private final MunicipalityRepository municipalities;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserAccountRepository accounts,
                               ClientRepository clients,
                               CountryRepository countries,
                               MunicipalityRepository municipalities,
                               PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.clients = clients;
        this.countries = countries;
        this.municipalities = municipalities;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserAccount register(RegisterRequest request) {
        requireKnownCountry(request.nacionalidadPais(), "nacionalidadPais");
        requireKnownCountry(request.residenciaPais(), "residenciaPais");
        requireMunicipalityInCountry(request.residenciaMunicipioId(), request.residenciaPais());

        UserAccount account = new UserAccount(request.correo(),
                passwordEncoder.encode(request.contrasena()), Role.CLIENTE);
        try {
            accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new EmailAlreadyRegisteredException();
        }

        clients.save(new Client(account.getId(),
                request.nombre(),
                request.nacionalidadPais(),
                request.residenciaPais(),
                request.residenciaMunicipioId(),
                Instant.now()));

        return account;
    }

    private void requireKnownCountry(String code, String field) {
        if (code != null && !countries.existsById(code)) {
            throw new InvalidFieldException(field, UNKNOWN_COUNTRY);
        }
    }

    private void requireMunicipalityInCountry(Long municipalityId, String countryCode) {
        if (municipalityId == null) {
            return;
        }
        if (countryCode == null) {
            throw new InvalidFieldException("residenciaMunicipioId", MUNICIPALITY_WITHOUT_COUNTRY);
        }
        if (!municipalities.existsByIdAndCountryCode(municipalityId, countryCode)) {
            throw new InvalidFieldException("residenciaMunicipioId", UNKNOWN_MUNICIPALITY);
        }
    }
}
