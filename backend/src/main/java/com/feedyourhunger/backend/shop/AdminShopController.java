package com.feedyourhunger.backend.shop;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/shops")
public class AdminShopController {

    private final ShopService shopService;
    private final ShopRegistrationService shopRegistrationService;

    public AdminShopController(ShopService shopService,
                               ShopRegistrationService shopRegistrationService) {
        this.shopService = shopService;
        this.shopRegistrationService = shopRegistrationService;
    }

    @GetMapping
    public ShopListResponse list(@RequestParam(required = false) ShopStatus estado,
                                 @RequestParam(required = false) String buscar) {
        return shopService.list(estado, buscar);
    }

    @GetMapping("/{id}")
    public ShopDetailResponse detail(@PathVariable Long id) {
        return shopService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShopCreatedResponse create(@Valid @RequestBody CreateShopRequest request) {
        return shopRegistrationService.register(request);
    }

    @PatchMapping("/{id}")
    public ShopDetailResponse update(@PathVariable Long id,
                                     @Valid @RequestBody UpdateShopRequest request) {
        return shopService.update(id, request);
    }

    @PostMapping("/{id}/suspension")
    public ShopDetailResponse suspend(@PathVariable Long id) {
        return shopService.suspend(id);
    }

    @PostMapping("/{id}/reactivation")
    public ShopDetailResponse reactivate(@PathVariable Long id) {
        return shopService.reactivate(id);
    }

    @PostMapping("/{id}/deactivation")
    public ShopDetailResponse deactivate(@PathVariable Long id) {
        return shopService.deactivate(id);
    }
}
