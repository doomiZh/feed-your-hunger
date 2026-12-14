package com.feedyourhunger.backend.catalog;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/client/origin")
public class ClientOriginController {

    private final CatalogService catalogService;

    public ClientOriginController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ClientOriginResponse origin(Authentication authentication) {
        return catalogService.clientOrigin(authentication.getName());
    }
}
