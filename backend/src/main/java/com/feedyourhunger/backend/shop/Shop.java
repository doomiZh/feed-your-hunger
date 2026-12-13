package com.feedyourhunger.backend.shop;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "comercio")
public class Shop {

    @Id
    private Long id;

    @Column(name = "nombre_comercio", nullable = false, length = 150)
    private String name;

    @Column(name = "direccion", nullable = false, length = 255)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private ShopStatus status;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "fecha_ultima_actualizacion")
    private Instant lastInventoryUpdate;

    protected Shop() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public ShopStatus getStatus() {
        return status;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public Instant getLastInventoryUpdate() {
        return lastInventoryUpdate;
    }

    public void updateDetails(String name, String address) {
        this.name = name;
        this.address = address;
    }

    public void changeStatus(ShopStatus status) {
        this.status = status;
    }

    public void updateLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }
}
