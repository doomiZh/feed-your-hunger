package com.feedyourhunger.backend.ingredientmap;

import com.feedyourhunger.backend.inventory.IngredientStatus;
import com.feedyourhunger.backend.inventory.SaleUnit;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IngredientMapRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public IngredientMapRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<MapRecipeResponse> findRecipe(long recipeId) {
        return jdbc.query("SELECT id, nombre FROM receta WHERE id = :id",
                        new MapSqlParameterSource("id", recipeId),
                        (rs, rowNum) -> new MapRecipeResponse(rs.getLong("id"), rs.getString("nombre")))
                .stream()
                .findFirst();
    }

    public List<MapIngredient> findIngredients(long recipeId) {
        return jdbc.query("""
                        SELECT i.id, i.nombre, i.estado, i.unidad_venta_referencia
                        FROM receta_ingrediente ri
                        JOIN ingrediente i ON i.id = ri.ingrediente_id
                        WHERE ri.receta_id = :id
                        ORDER BY ri.unidad = 'AL_GUSTO', i.nombre, i.id
                        """,
                new MapSqlParameterSource("id", recipeId),
                (rs, rowNum) -> new MapIngredient(
                        rs.getLong("id"),
                        rs.getString("nombre"),
                        IngredientStatus.valueOf(rs.getString("estado")),
                        SaleUnit.valueOf(rs.getString("unidad_venta_referencia"))));
    }

    public List<NearbyAvailability> findNearbyAvailability(long recipeId, double latitude, double longitude,
                                                           int radiusMeters) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("recipeId", recipeId)
                .addValue("lat", latitude)
                .addValue("lon", longitude)
                .addValue("radius", radiusMeters);
        return jdbc.query("""
                        WITH punto AS (
                            SELECT ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography AS ubicacion
                        )
                        SELECT c.id AS comercio_id,
                               c.nombre_comercio,
                               c.direccion,
                               c.logo_url,
                               ST_Y(c.ubicacion::geometry) AS latitud,
                               ST_X(c.ubicacion::geometry) AS longitud,
                               ST_Distance(c.ubicacion, punto.ubicacion) AS distancia,
                               c.fecha_ultima_actualizacion,
                               d.ingrediente_id,
                               d.precio
                        FROM punto
                        JOIN comercio c
                          ON c.estado = 'ACTIVO'
                         AND ST_DWithin(c.ubicacion, punto.ubicacion, :radius)
                        JOIN disponibilidad_comercio d
                          ON d.comercio_id = c.id AND d.disponible
                        JOIN receta_ingrediente ri
                          ON ri.ingrediente_id = d.ingrediente_id AND ri.receta_id = :recipeId
                        JOIN ingrediente i
                          ON i.id = d.ingrediente_id AND i.estado = 'ACTIVO'
                        ORDER BY distancia, c.id, d.ingrediente_id
                        """,
                params,
                (rs, rowNum) -> new NearbyAvailability(
                        rs.getLong("comercio_id"),
                        rs.getString("nombre_comercio"),
                        rs.getString("direccion"),
                        rs.getString("logo_url"),
                        rs.getDouble("latitud"),
                        rs.getDouble("longitud"),
                        rs.getDouble("distancia"),
                        rs.getObject("fecha_ultima_actualizacion", OffsetDateTime.class),
                        rs.getLong("ingrediente_id"),
                        rs.getBigDecimal("precio")));
    }

    public Optional<ResidenceLocationResponse> findClientResidence(String email) {
        return jdbc.query("""
                        SELECT m.nombre,
                               ST_Y(m.ubicacion::geometry) AS latitud,
                               ST_X(m.ubicacion::geometry) AS longitud
                        FROM usuario u
                        JOIN cliente c ON c.id = u.id
                        JOIN municipio m ON m.id = c.residencia_municipio_id
                        WHERE u.correo = :email
                        """,
                        new MapSqlParameterSource("email", email),
                        (rs, rowNum) -> new ResidenceLocationResponse(
                                rs.getString("nombre"),
                                rs.getDouble("latitud"),
                                rs.getDouble("longitud")))
                .stream()
                .findFirst();
    }
}
