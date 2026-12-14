package com.feedyourhunger.backend.inventory;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shop/inventory")
public class ShopInventoryController {

    private final InventoryService inventoryService;

    public ShopInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public InventoryResponse list(Authentication authentication,
                                  @RequestParam(required = false) String buscar,
                                  @RequestParam(defaultValue = "false") boolean soloDisponibles,
                                  @RequestParam(defaultValue = "0") int pagina) {
        return inventoryService.list(authentication.getName(), buscar, soloDisponibles, pagina);
    }

    @PutMapping("/{ingredienteId}")
    public InventoryUpdatedResponse update(Authentication authentication,
                                           @PathVariable Long ingredienteId,
                                           @Valid @RequestBody UpdateInventoryRequest request) {
        return inventoryService.update(authentication.getName(), ingredienteId, request);
    }
}
