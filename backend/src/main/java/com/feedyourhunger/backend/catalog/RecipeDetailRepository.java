package com.feedyourhunger.backend.catalog;

import com.feedyourhunger.backend.geography.CountryResponse;
import com.feedyourhunger.backend.geography.MunicipalityResponse;
import com.feedyourhunger.backend.inventory.IngredientStatus;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeDetailRepository {

    static final String MAIN_INGREDIENT_CATEGORY = "Ingrediente principal";
    static final int SIMILAR_LIMIT = 6;

    private final NamedParameterJdbcTemplate jdbc;

    public RecipeDetailRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<RecipeSummary> findRecipe(Long id) {
        return jdbc.query("""
                        SELECT r.id,
                               r.nombre,
                               r.descripcion_corta,
                               r.imagen_url,
                               r.raciones,
                               r.tiempo_preparacion_min,
                               r.procedimiento,
                               r.valoracion_promedio,
                               r.numero_valoraciones,
                               r.costo_estimado,
                               p.codigo AS pais_codigo,
                               p.nombre AS pais_nombre,
                               m.id AS municipio_id,
                               m.nombre AS municipio_nombre
                        FROM receta r
                        JOIN pais p ON p.codigo = r.origen_pais
                        LEFT JOIN municipio m ON m.id = r.origen_municipio_id
                        WHERE r.id = :id
                        """,
                        new MapSqlParameterSource("id", id),
                        (rs, rowNum) -> {
                            long municipalityId = rs.getLong("municipio_id");
                            MunicipalityResponse municipality = rs.wasNull()
                                    ? null
                                    : new MunicipalityResponse(municipalityId, rs.getString("municipio_nombre"));
                            return new RecipeSummary(
                                    rs.getLong("id"),
                                    rs.getString("nombre"),
                                    rs.getString("descripcion_corta"),
                                    rs.getString("imagen_url"),
                                    rs.getObject("raciones", Integer.class),
                                    rs.getObject("tiempo_preparacion_min", Integer.class),
                                    rs.getString("procedimiento"),
                                    new CountryResponse(rs.getString("pais_codigo"), rs.getString("pais_nombre")),
                                    municipality,
                                    rs.getBigDecimal("valoracion_promedio"),
                                    rs.getInt("numero_valoraciones"),
                                    rs.getBigDecimal("costo_estimado"));
                        })
                .stream()
                .findFirst();
    }

    public List<RecipeIngredientResponse> findIngredients(Long recipeId) {
        return jdbc.query("""
                        SELECT i.id, i.nombre, ri.cantidad, ri.unidad, i.estado
                        FROM receta_ingrediente ri
                        JOIN ingrediente i ON i.id = ri.ingrediente_id
                        WHERE ri.receta_id = :id
                        ORDER BY ri.unidad = 'AL_GUSTO', i.nombre, i.id
                        """,
                new MapSqlParameterSource("id", recipeId),
                (rs, rowNum) -> new RecipeIngredientResponse(
                        rs.getLong("id"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("cantidad"),
                        RecipeUnit.valueOf(rs.getString("unidad")),
                        IngredientStatus.valueOf(rs.getString("estado"))));
    }

    public List<RecipeCategoryResponse> findCategories(Long recipeId) {
        Map<Long, RecipeCategoryResponse> categories = new LinkedHashMap<>();
        jdbc.query("""
                        SELECT c.id AS categoria_id,
                               c.nombre AS categoria_nombre,
                               o.id AS opcion_id,
                               o.nombre AS opcion_nombre
                        FROM receta_opcion ro
                        JOIN opcion_categoria o ON o.id = ro.opcion_id
                        JOIN categoria c ON c.id = o.categoria_id
                        WHERE ro.receta_id = :id
                        ORDER BY c.id, o.nombre
                        """,
                new MapSqlParameterSource("id", recipeId),
                rs -> {
                    long categoryId = rs.getLong("categoria_id");
                    RecipeCategoryResponse category = categories.get(categoryId);
                    if (category == null) {
                        category = new RecipeCategoryResponse(categoryId, rs.getString("categoria_nombre"),
                                new ArrayList<>());
                        categories.put(categoryId, category);
                    }
                    category.opciones().add(new CategoryOptionResponse(
                            rs.getLong("opcion_id"),
                            rs.getString("opcion_nombre")));
                });
        return List.copyOf(categories.values());
    }

    public List<RecipeCardResponse> findSimilar(Long recipeId) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", recipeId)
                .addValue("category", MAIN_INGREDIENT_CATEGORY)
                .addValue("limit", SIMILAR_LIMIT);
        return jdbc.query("""
                        WITH ingredientes_comunes AS (
                            SELECT ri.receta_id, count(*) AS total
                            FROM receta_ingrediente ri
                            JOIN receta_ingrediente base
                              ON base.ingrediente_id = ri.ingrediente_id AND base.receta_id = :id
                            WHERE ri.receta_id <> :id
                            GROUP BY ri.receta_id
                        ),
                        opciones_comunes AS (
                            SELECT ro.receta_id, count(*) AS total
                            FROM receta_opcion ro
                            JOIN receta_opcion base
                              ON base.opcion_id = ro.opcion_id AND base.receta_id = :id
                            JOIN opcion_categoria o ON o.id = ro.opcion_id
                            JOIN categoria c ON c.id = o.categoria_id AND c.nombre = :category
                            WHERE ro.receta_id <> :id
                            GROUP BY ro.receta_id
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
                        FROM receta r
                        JOIN pais p ON p.codigo = r.origen_pais
                        LEFT JOIN ingredientes_comunes i ON i.receta_id = r.id
                        LEFT JOIN opciones_comunes o ON o.receta_id = r.id
                        WHERE coalesce(o.total, 0) >= 1 OR coalesce(i.total, 0) >= 2
                        ORDER BY coalesce(i.total, 0) + coalesce(o.total, 0) DESC,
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
}
