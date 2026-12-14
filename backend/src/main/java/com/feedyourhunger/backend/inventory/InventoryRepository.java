package com.feedyourhunger.backend.inventory;

import com.feedyourhunger.backend.shop.ShopStatus;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryRepository {

    private static final String ITEM_SELECT = """
            SELECT i.id,
                   i.nombre,
                   i.unidad_venta_referencia,
                   i.estado,
                   coalesce(d.disponible, false) AS disponible,
                   d.precio,
                   d.fecha_actualizacion,
                   (SELECT max(o.fecha_fin)
                    FROM oferta o
                    WHERE o.comercio_id = :shopId
                      AND o.ingrediente_id = i.id
                      AND o.estado = 'VIGENTE'
                      AND o.fecha_fin >= current_date) AS oferta_vigente_hasta
            FROM ingrediente i
            LEFT JOIN disponibilidad_comercio d
                   ON d.ingrediente_id = i.id
                  AND d.comercio_id = :shopId
            """;

    private static final String FILTERS = """
            WHERE i.nombre ILIKE :pattern ESCAPE '!'
              AND (:onlyAvailable = false OR d.disponible)
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public InventoryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<InventoryShop> findShopByEmail(String email) {
        List<InventoryShop> shops = jdbc.query("""
                        SELECT c.id, c.nombre_comercio, c.estado, c.fecha_ultima_actualizacion
                        FROM comercio c
                        JOIN usuario u ON u.id = c.id
                        WHERE u.correo = :email
                        """,
                new MapSqlParameterSource("email", email),
                (rs, rowNum) -> new InventoryShop(
                        rs.getLong("id"),
                        rs.getString("nombre_comercio"),
                        ShopStatus.valueOf(rs.getString("estado")),
                        toInstant(rs, "fecha_ultima_actualizacion")));
        return shops.stream().findFirst();
    }

    public List<InventoryItemResponse> findItems(Long shopId, String pattern, boolean onlyAvailable,
                                                 int limit, int offset) {
        MapSqlParameterSource params = filterParams(shopId, pattern, onlyAvailable)
                .addValue("limit", limit)
                .addValue("offset", offset);
        return jdbc.query(ITEM_SELECT + FILTERS + """
                        ORDER BY i.nombre, i.id
                        LIMIT :limit OFFSET :offset
                        """,
                params, this::mapItem);
    }

    public long countItems(Long shopId, String pattern, boolean onlyAvailable) {
        Long total = jdbc.queryForObject("""
                        SELECT count(*)
                        FROM ingrediente i
                        LEFT JOIN disponibilidad_comercio d
                               ON d.ingrediente_id = i.id
                              AND d.comercio_id = :shopId
                        """ + FILTERS,
                filterParams(shopId, pattern, onlyAvailable), Long.class);
        return total == null ? 0 : total;
    }

    public Optional<InventoryItemResponse> findItem(Long shopId, Long ingredientId) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("shopId", shopId)
                .addValue("ingredientId", ingredientId);
        return jdbc.query(ITEM_SELECT + "WHERE i.id = :ingredientId", params, this::mapItem)
                .stream()
                .findFirst();
    }

    public Optional<IngredientStatus> findIngredientStatus(Long ingredientId) {
        return jdbc.query("SELECT estado FROM ingrediente WHERE id = :id",
                        new MapSqlParameterSource("id", ingredientId),
                        (rs, rowNum) -> IngredientStatus.valueOf(rs.getString("estado")))
                .stream()
                .findFirst();
    }

    public void save(Long shopId, Long ingredientId, boolean available, BigDecimal price, Instant now) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("shopId", shopId)
                .addValue("ingredientId", ingredientId)
                .addValue("available", available)
                .addValue("price", price, Types.NUMERIC)
                .addValue("now", toOffsetDateTime(now));
        jdbc.update("""
                INSERT INTO disponibilidad_comercio
                       (comercio_id, ingrediente_id, disponible, precio, fecha_actualizacion)
                VALUES (:shopId, :ingredientId, :available, :price, :now)
                ON CONFLICT (comercio_id, ingrediente_id) DO UPDATE
                SET disponible = EXCLUDED.disponible,
                    precio = coalesce(EXCLUDED.precio, disponibilidad_comercio.precio),
                    fecha_actualizacion = EXCLUDED.fecha_actualizacion
                """, params);
    }

    public void updateShopLastUpdate(Long shopId, Instant now) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("shopId", shopId)
                .addValue("now", toOffsetDateTime(now));
        jdbc.update("UPDATE comercio SET fecha_ultima_actualizacion = :now WHERE id = :shopId", params);
    }

    private MapSqlParameterSource filterParams(Long shopId, String pattern, boolean onlyAvailable) {
        return new MapSqlParameterSource()
                .addValue("shopId", shopId)
                .addValue("pattern", pattern)
                .addValue("onlyAvailable", onlyAvailable);
    }

    private InventoryItemResponse mapItem(ResultSet rs, int rowNum) throws SQLException {
        return new InventoryItemResponse(
                rs.getLong("id"),
                rs.getString("nombre"),
                SaleUnit.valueOf(rs.getString("unidad_venta_referencia")),
                IngredientStatus.valueOf(rs.getString("estado")),
                rs.getBoolean("disponible"),
                rs.getBigDecimal("precio"),
                toInstant(rs, "fecha_actualizacion"),
                rs.getObject("oferta_vigente_hasta", LocalDate.class));
    }

    private static Instant toInstant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
