package com.feedyourhunger.backend.offer;

import com.feedyourhunger.backend.catalog.RecipeCardResponse;
import com.feedyourhunger.backend.geography.CountryResponse;
import com.feedyourhunger.backend.inventory.SaleUnit;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OfferRepository {

    static final int RECOMMENDED_LIMIT = 6;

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

    public Optional<OfferDetailResponse> findVisibleDetail(Long id) {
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
                               c.logo_url,
                               c.direccion
                        """ + VISIBLE_OFFERS + "AND o.id = :id",
                        new MapSqlParameterSource("id", id),
                        (rs, rowNum) -> new OfferDetailResponse(
                                rs.getLong("id"),
                                new OfferIngredientResponse(rs.getLong("ingrediente_id"),
                                        rs.getString("ingrediente_nombre")),
                                rs.getBigDecimal("precio_ofertado"),
                                SaleUnit.valueOf(rs.getString("unidad_venta_referencia")),
                                rs.getObject("fecha_fin", LocalDate.class),
                                rs.getString("imagen_url"),
                                new OfferShopDetailResponse(rs.getLong("comercio_id"), rs.getString("nombre_comercio"),
                                        rs.getString("logo_url"), rs.getString("direccion")),
                                List.of()))
                .stream()
                .findFirst();
    }

    public List<RecipeCardResponse> findRecommendedRecipes(long ingredientId, String clientEmail) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("ingredientId", ingredientId)
                .addValue("email", clientEmail, Types.VARCHAR)
                .addValue("limit", RECOMMENDED_LIMIT);
        return jdbc.query("""
                        WITH cliente_actual AS (
                            SELECT c.id, c.nacionalidad_pais, c.residencia_pais, c.residencia_municipio_id
                            FROM cliente c
                            JOIN usuario u ON u.id = c.id
                            WHERE u.correo = :email
                        ),
                        gustadas AS (
                            SELECT v.receta_id
                            FROM valoracion v
                            JOIN cliente_actual ca ON ca.id = v.cliente_id
                            WHERE v.puntuacion >= 4
                            UNION
                            SELECT cp.receta_origen_id
                            FROM copia_personal_receta cp
                            JOIN cliente_actual ca ON ca.id = cp.cliente_id
                            WHERE cp.receta_origen_id IS NOT NULL
                        ),
                        opciones_gustadas AS (
                            SELECT DISTINCT ro.opcion_id
                            FROM receta_opcion ro
                            JOIN gustadas g ON g.receta_id = ro.receta_id
                        ),
                        paises_gustados AS (
                            SELECT DISTINCT r.origen_pais
                            FROM receta r
                            JOIN gustadas g ON g.receta_id = r.id
                        ),
                        candidatas AS (
                            SELECT DISTINCT ri.receta_id
                            FROM receta_ingrediente ri
                            WHERE ri.ingrediente_id = :ingredientId
                        ),
                        puntuadas AS (
                            SELECT r.*,
                                   (CASE WHEN r.origen_pais = ca.nacionalidad_pais THEN 1 ELSE 0 END
                                    + CASE WHEN r.origen_pais = ca.residencia_pais THEN 1 ELSE 0 END
                                    + CASE WHEN r.origen_municipio_id = ca.residencia_municipio_id THEN 1 ELSE 0 END)
                                       AS encaje,
                                   ((SELECT count(*)
                                     FROM receta_opcion ro
                                     JOIN opciones_gustadas og ON og.opcion_id = ro.opcion_id
                                     WHERE ro.receta_id = r.id)
                                    + CASE WHEN r.origen_pais IN (SELECT origen_pais FROM paises_gustados)
                                           THEN 1 ELSE 0 END) AS afinidad
                            FROM receta r
                            JOIN candidatas cand ON cand.receta_id = r.id
                            LEFT JOIN cliente_actual ca ON true
                        )
                        SELECT r.id,
                               r.nombre,
                               r.descripcion_corta,
                               r.imagen_url,
                               r.tiempo_preparacion_min,
                               r.valoracion_promedio,
                               r.numero_valoraciones,
                               r.costo_estimado,
                               p.codigo AS pais_codigo,
                               p.nombre AS pais_nombre
                        FROM puntuadas r
                        JOIN pais p ON p.codigo = r.origen_pais
                        ORDER BY r.encaje DESC,
                                 r.afinidad DESC,
                                 r.tendencia DESC NULLS LAST,
                                 r.valoracion_promedio DESC NULLS LAST,
                                 r.nombre,
                                 r.id
                        LIMIT :limit
                        """,
                params,
                (rs, rowNum) -> new RecipeCardResponse(
                        rs.getLong("id"),
                        rs.getString("nombre"),
                        rs.getString("descripcion_corta"),
                        rs.getString("imagen_url"),
                        rs.getObject("tiempo_preparacion_min", Integer.class),
                        rs.getBigDecimal("valoracion_promedio"),
                        rs.getInt("numero_valoraciones"),
                        rs.getBigDecimal("costo_estimado"),
                        new CountryResponse(rs.getString("pais_codigo"), rs.getString("pais_nombre"))));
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
