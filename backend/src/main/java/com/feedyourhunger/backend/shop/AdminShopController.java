package com.feedyourhunger.backend.shop;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/shops")
public class AdminShopController {

    private final ShopService shopService;

    public AdminShopController(ShopService shopService) {
        this.shopService = shopService;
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
}
