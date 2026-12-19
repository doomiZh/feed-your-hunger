package com.feedyourhunger.backend.offer;

import com.feedyourhunger.backend.inventory.SaleUnit;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OfferRepository {

    private static final String VISIBLE_OFFERS = """
            FROM oferta o
            JOIN disponibilidad_comercio d
              ON d.comercio_id = o.comercio_id
             AND d.ingrediente_id = o.ingrediente_id
             AND d.disponible
            JOIN comercio c
              ON c.id = o.comercio_id
             AND c.estado = 'ACTIVO'
            JOIN ingrediente i
              ON i.id = o.ingrediente_id
             AND i.estado = 'ACTIVO'
            WHERE o.estado = 'VIGENTE'
              AND o.fecha_fin >= current_date
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public OfferRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<OfferCardResponse> findVisible(OfferSort sort, int limit, int offset) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("limit", limit)
                .addValue("offset", offset);
        return jdbc.query("""
                        SELECT o.id,
                               o.precio_ofertado,
                               o.fecha_fin,
                               o.imagen_url,
                               i.id AS ingrediente_id,
                               i.nombre AS ingrediente_nombre,
                               i.unidad_venta_referencia,
                               c.id AS comercio_id,
                               c.nombre_comercio,
                               c.logo_url
                        """ + VISIBLE_OFFERS + "ORDER BY " + sort.orderBy() + " LIMIT :limit OFFSET :offset",
                params,
                (rs, rowNum) -> new OfferCardResponse(
                        rs.getLong("id"),
                        new OfferIngredientResponse(rs.getLong("ingrediente_id"), rs.getString("ingrediente_nombre")),
                        rs.getBigDecimal("precio_ofertado"),
                        SaleUnit.valueOf(rs.getString("unidad_venta_referencia")),
                        rs.getObject("fecha_fin", LocalDate.class),
                        rs.getString("imagen_url"),
                        new OfferShopResponse(rs.getLong("comercio_id"), rs.getString("nombre_comercio"),
                                rs.getString("logo_url"))));
    }

    public long countVisible() {
        Long total = jdbc.queryForObject("SELECT count(*) " + VISIBLE_OFFERS, new MapSqlParameterSource(), Long.class);
        return total == null ? 0 : total;
    }

    public int expireOutdated() {
        return jdbc.update("""
                UPDATE oferta
                SET estado = 'VENCIDA'
                WHERE estado = 'VIGENTE'
                  AND fecha_fin < current_date
                """, new MapSqlParameterSource());
    }
}
