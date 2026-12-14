package com.feedyourhunger.backend.catalog;

import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ClientRecipeRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ClientRecipeRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> findClientId(String email) {
        return jdbc.queryForList("""
                        SELECT c.id
                        FROM cliente c
                        JOIN usuario u ON u.id = c.id
                        WHERE u.correo = :email
                        """,
                        new MapSqlParameterSource("email", email), Long.class)
                .stream()
                .findFirst();
    }

    public boolean existsRecipe(Long recipeId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM receta WHERE id = :id)",
                new MapSqlParameterSource("id", recipeId), Boolean.class));
    }

    public boolean lockRecipe(Long recipeId) {
        return !jdbc.queryForList("SELECT id FROM receta WHERE id = :id FOR UPDATE",
                new MapSqlParameterSource("id", recipeId), Long.class).isEmpty();
    }

    public Optional<Integer> findRating(Long clientId, Long recipeId) {
        return jdbc.queryForList("""
                        SELECT puntuacion
                        FROM valoracion
                        WHERE cliente_id = :client AND receta_id = :recipe
                        """,
                        params(clientId, recipeId), Integer.class)
                .stream()
                .findFirst();
    }

    public void saveRating(Long clientId, Long recipeId, int score) {
        jdbc.update("""
                        INSERT INTO valoracion (cliente_id, receta_id, puntuacion)
                        VALUES (:client, :recipe, :score)
                        ON CONFLICT (cliente_id, receta_id)
                        DO UPDATE SET puntuacion = EXCLUDED.puntuacion, fecha = now()
                        """,
                params(clientId, recipeId).addValue("score", score));
    }

    public RecipeRatingResponse refreshAverage(Long recipeId, int score) {
        return jdbc.queryForObject("""
                        UPDATE receta r
                        SET valoracion_promedio = s.promedio,
                            numero_valoraciones = s.total
                        FROM (
                            SELECT round(avg(puntuacion), 2) AS promedio, count(*)::int AS total
                            FROM valoracion
                            WHERE receta_id = :recipe
                        ) s
                        WHERE r.id = :recipe
                        RETURNING r.valoracion_promedio, r.numero_valoraciones
                        """,
                new MapSqlParameterSource("recipe", recipeId),
                (rs, rowNum) -> new RecipeRatingResponse(
                        score,
                        rs.getBigDecimal("valoracion_promedio"),
                        rs.getInt("numero_valoraciones")));
    }

    public Optional<Long> findCopyId(Long clientId, Long recipeId) {
        return jdbc.queryForList("""
                        SELECT id
                        FROM copia_personal_receta
                        WHERE cliente_id = :client AND receta_origen_id = :recipe
                        """,
                        params(clientId, recipeId), Long.class)
                .stream()
                .findFirst();
    }

    public Optional<Long> insertCopy(Long clientId, Long recipeId) {
        return jdbc.queryForList("""
                        INSERT INTO copia_personal_receta (cliente_id, receta_origen_id, nombre,
                                                           procedimiento_personalizado, raciones)
                        SELECT :client, r.id, r.nombre, r.procedimiento, r.raciones
                        FROM receta r
                        WHERE r.id = :recipe
                        ON CONFLICT (cliente_id, receta_origen_id) DO NOTHING
                        RETURNING id
                        """,
                        params(clientId, recipeId), Long.class)
                .stream()
                .findFirst();
    }

    public void copyIngredients(Long copyId, Long recipeId) {
        jdbc.update("""
                        INSERT INTO copia_ingrediente (copia_id, ingrediente_id, cantidad, unidad)
                        SELECT :copy, ri.ingrediente_id, ri.cantidad, ri.unidad
                        FROM receta_ingrediente ri
                        WHERE ri.receta_id = :recipe
                        """,
                new MapSqlParameterSource()
                        .addValue("copy", copyId)
                        .addValue("recipe", recipeId));
    }

    private static MapSqlParameterSource params(Long clientId, Long recipeId) {
        return new MapSqlParameterSource()
                .addValue("client", clientId)
                .addValue("recipe", recipeId);
    }
}
