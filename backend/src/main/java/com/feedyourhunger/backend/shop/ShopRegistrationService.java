package com.feedyourhunger.backend.shop;

import com.feedyourhunger.backend.account.PasswordGenerator;
import com.feedyourhunger.backend.account.Role;
import com.feedyourhunger.backend.account.UserAccount;
import com.feedyourhunger.backend.account.UserAccountRepository;
import com.feedyourhunger.backend.geography.GeocodedAddress;
import com.feedyourhunger.backend.geography.GeocodingClient;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopRegistrationService {

    private final GeocodingClient geocodingClient;
    private final PasswordGenerator passwordGenerator;
    private final PasswordEncoder passwordEncoder;
    private final UserAccountRepository userAccountRepository;
    private final ShopRepository shopRepository;

    public ShopRegistrationService(GeocodingClient geocodingClient,
                                   PasswordGenerator passwordGenerator,
                                   PasswordEncoder passwordEncoder,
                                   UserAccountRepository userAccountRepository,
                                   ShopRepository shopRepository) {
        this.geocodingClient = geocodingClient;
        this.passwordGenerator = passwordGenerator;
        this.passwordEncoder = passwordEncoder;
        this.userAccountRepository = userAccountRepository;
        this.shopRepository = shopRepository;
    }

    @Transactional
    public ShopCreatedResponse register(CreateShopRequest request) {
        GeocodedAddress location = geocodingClient.geocode(request.direccion());
        String password = passwordGenerator.generate();

        UserAccount account = new UserAccount(request.correo(), passwordEncoder.encode(password), Role.COMERCIO);
        try {
            account = userAccountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new ShopEmailAlreadyUsedException(exception);
        }

        shopRepository.insertShop(account.getId(), request.nombre(), request.direccion(),
                location.latitude(), location.longitude());

        return new ShopCreatedResponse(account.getId(), request.nombre(), request.correo(), password);
    }
}
