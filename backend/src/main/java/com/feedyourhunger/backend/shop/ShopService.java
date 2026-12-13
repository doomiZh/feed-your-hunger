package com.feedyourhunger.backend.shop;

import com.feedyourhunger.backend.account.UserAccount;
import com.feedyourhunger.backend.geography.GeocodedAddress;
import com.feedyourhunger.backend.geography.GeocodingClient;
import com.feedyourhunger.backend.account.UserAccountRepository;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopService {

    private static final Collection<ShopStatus> ACTIVE_TAB =
            EnumSet.of(ShopStatus.ACTIVO, ShopStatus.SUSPENDIDO);
    private static final Collection<ShopStatus> CLOSED_TAB = EnumSet.of(ShopStatus.BAJA);

    private static final String SHOP_CLOSED =
            "Este comercio está dado de baja y no se puede editar.";
    private static final String CANNOT_SUSPEND_CLOSED =
            "Este comercio está dado de baja y no se puede suspender.";
    private static final String ALREADY_SUSPENDED = "Este comercio ya está suspendido.";
    private static final String ONLY_SUSPENDED_CAN_BE_REACTIVATED =
            "Solo se puede reactivar un comercio suspendido.";
    private static final String ALREADY_CLOSED = "Este comercio ya está dado de baja.";

    private final ShopRepository shopRepository;
    private final UserAccountRepository userAccountRepository;
    private final GeocodingClient geocodingClient;

    public ShopService(ShopRepository shopRepository,
                       UserAccountRepository userAccountRepository,
                       GeocodingClient geocodingClient) {
        this.shopRepository = shopRepository;
        this.userAccountRepository = userAccountRepository;
        this.geocodingClient = geocodingClient;
    }

    @Transactional(readOnly = true)
    public ShopListResponse list(ShopStatus estado, String buscar) {
        Collection<ShopStatus> statuses = estado == null ? ACTIVE_TAB : EnumSet.of(estado);
        String search = buscar == null ? "" : buscar.strip();

        List<ShopSummaryResponse> shops = shopRepository
                .findByStatusInAndNameContainingIgnoreCaseOrderByNameAsc(statuses, search)
                .stream()
                .map(shop -> new ShopSummaryResponse(
                        shop.getId(),
                        shop.getName(),
                        shop.getAddress(),
                        shop.getStatus(),
                        shop.getLastInventoryUpdate(),
                        shop.getLogoUrl()))
                .toList();

        return new ShopListResponse(shops,
                shopRepository.countByStatusIn(ACTIVE_TAB),
                shopRepository.countByStatusIn(CLOSED_TAB));
    }

    @Transactional(readOnly = true)
    public ShopDetailResponse findById(Long id) {
        Shop shop = shopRepository.findById(id).orElseThrow(() -> new ShopNotFoundException(id));
        String email = userAccountRepository.findById(id)
                .map(UserAccount::getEmail)
                .orElse(null);
        ShopLocation location = shopRepository.findLocationById(id).orElse(null);

        return new ShopDetailResponse(
                shop.getId(),
                email,
                shop.getName(),
                shop.getAddress(),
                shop.getStatus(),
                shop.getLogoUrl(),
                shop.getLastInventoryUpdate(),
                location == null ? null : location.getLatitude(),
                location == null ? null : location.getLongitude());
    }

    @Transactional
    public ShopDetailResponse update(Long id, UpdateShopRequest request) {
        Shop shop = find(id);
        if (shop.getStatus() == ShopStatus.BAJA) {
            throw new ShopStateException(SHOP_CLOSED);
        }

        if (!request.direccion().equals(shop.getAddress())) {
            GeocodedAddress location = geocodingClient.geocode(request.direccion());
            shopRepository.updateLocation(id, location.latitude(), location.longitude());
        }
        shop.updateDetails(request.nombre(), request.direccion());

        return findById(id);
    }

    @Transactional
    public ShopDetailResponse suspend(Long id) {
        Shop shop = find(id);
        if (shop.getStatus() == ShopStatus.BAJA) {
            throw new ShopStateException(CANNOT_SUSPEND_CLOSED);
        }
        if (shop.getStatus() == ShopStatus.SUSPENDIDO) {
            throw new ShopStateException(ALREADY_SUSPENDED);
        }
        shop.changeStatus(ShopStatus.SUSPENDIDO);
        return findById(id);
    }

    @Transactional
    public ShopDetailResponse reactivate(Long id) {
        Shop shop = find(id);
        if (shop.getStatus() != ShopStatus.SUSPENDIDO) {
            throw new ShopStateException(ONLY_SUSPENDED_CAN_BE_REACTIVATED);
        }
        shop.changeStatus(ShopStatus.ACTIVO);
        return findById(id);
    }

    @Transactional
    public ShopDetailResponse deactivate(Long id) {
        Shop shop = find(id);
        if (shop.getStatus() == ShopStatus.BAJA) {
            throw new ShopStateException(ALREADY_CLOSED);
        }
        shop.changeStatus(ShopStatus.BAJA);
        return findById(id);
    }

    private Shop find(Long id) {
        return shopRepository.findById(id).orElseThrow(() -> new ShopNotFoundException(id));
    }
}
