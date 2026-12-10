package com.feedyourhunger.backend.shop;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShopRepository extends JpaRepository<Shop, Long> {

    List<Shop> findByStatusInAndNameContainingIgnoreCaseOrderByNameAsc(Collection<ShopStatus> statuses,
                                                                       String name);

    long countByStatusIn(Collection<ShopStatus> statuses);

    @Query(value = """
            SELECT ST_Y(ubicacion::geometry) AS latitude,
                   ST_X(ubicacion::geometry) AS longitude
            FROM comercio
            WHERE id = :id
            """, nativeQuery = true)
    Optional<ShopLocation> findLocationById(@Param("id") Long id);

    @Modifying
    @Query(value = """
            INSERT INTO comercio (id, nombre_comercio, direccion, ubicacion, estado)
            VALUES (:id, :name, :address,
                    ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, 'ACTIVO')
            """, nativeQuery = true)
    void insertShop(@Param("id") Long id,
                    @Param("name") String name,
                    @Param("address") String address,
                    @Param("latitude") double latitude,
                    @Param("longitude") double longitude);

    @Modifying
    @Query(value = """
            UPDATE comercio
            SET ubicacion = ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography
            WHERE id = :id
            """, nativeQuery = true)
    void updateLocation(@Param("id") Long id,
                        @Param("latitude") double latitude,
                        @Param("longitude") double longitude);
}
