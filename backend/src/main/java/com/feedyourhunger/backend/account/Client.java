package com.feedyourhunger.backend.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "cliente")
public class Client {

    @Id
    private Long id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String name;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "nacionalidad_pais", length = 2)
    private String nationalityCountry;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "residencia_pais", length = 2)
    private String residenceCountry;

    @Column(name = "residencia_municipio_id")
    private Long residenceMunicipalityId;

    @Column(name = "fecha_consentimiento", nullable = false)
    private Instant consentGivenAt;

    protected Client() {
    }

    public Client(Long id, String name, String nationalityCountry, String residenceCountry,
                  Long residenceMunicipalityId, Instant consentGivenAt) {
        this.id = id;
        this.name = name;
        this.nationalityCountry = nationalityCountry;
        this.residenceCountry = residenceCountry;
        this.residenceMunicipalityId = residenceMunicipalityId;
        this.consentGivenAt = consentGivenAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNationalityCountry() {
        return nationalityCountry;
    }

    public String getResidenceCountry() {
        return residenceCountry;
    }

    public Long getResidenceMunicipalityId() {
        return residenceMunicipalityId;
    }

    public Instant getConsentGivenAt() {
        return consentGivenAt;
    }
}
