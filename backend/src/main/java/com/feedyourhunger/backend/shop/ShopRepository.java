package com.feedyourhunger.backend.shop;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
