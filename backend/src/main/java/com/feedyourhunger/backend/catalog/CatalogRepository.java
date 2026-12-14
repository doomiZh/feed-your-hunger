package com.feedyourhunger.backend.catalog;

import com.feedyourhunger.backend.geography.CountryResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogRepository {

    private static final String RECIPE_FROM = """
            FROM receta r
            JOIN pais p ON p.codigo = r.origen_pais
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public CatalogRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RecipeCardResponse> findRecipes(RecipeFilter filter, int limit, int offset) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("limit", limit)
                .addValue("offset", offset);
        String where = buildWhere(filter, params);
        return jdbc.query("""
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
                        """ + RECIPE_FROM + where + """
                        ORDER BY r.tendencia DESC NULLS LAST,
                                 r.valoracion_promedio DESC NULLS LAST,
                                 r.nombre,
                                 r.id
                        LIMIT :limit OFFSET :offset
                        """,
                params, this::mapRecipe);
    }

    public long countRecipes(RecipeFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = buildWhere(filter, params);
        Long total = jdbc.queryForObject("SELECT count(*) " + RECIPE_FROM + where, params, Long.class);
        return total == null ? 0 : total;
    }

    public List<SelectedOption> findOptions(List<Long> optionIds) {
        if (optionIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query("""
                        SELECT o.id, o.categoria_id, c.combinacion_filtro
                        FROM opcion_categoria o
                        JOIN categoria c ON c.id = o.categoria_id
                        WHERE o.id IN (:ids)
                        """,
                new MapSqlParameterSource("ids", optionIds),
                (rs, rowNum) -> new SelectedOption(
                        rs.getLong("id"),
                        rs.getLong("categoria_id"),
                        FilterCombination.valueOf(rs.getString("combinacion_filtro"))));
    }

    public List<RecipeCountryResponse> findCountriesWithRecipes() {
        return jdbc.query("""
                        SELECT p.codigo, p.nombre, p.continente
                        FROM pais p
                        WHERE EXISTS (SELECT 1 FROM receta r WHERE r.origen_pais = p.codigo)
                        ORDER BY p.nombre
                        """,
                (rs, rowNum) -> new RecipeCountryResponse(
                        rs.getString("codigo"),
                        rs.getString("nombre"),
                        Continent.fromDatabase(rs.getString("continente"))));
    }

    public List<CategoryResponse> findCategories() {
        Map<Long, CategoryResponse> categories = new LinkedHashMap<>();
        jdbc.query("""
                        SELECT c.id AS categoria_id,
                               c.nombre AS categoria_nombre,
                               c.combinacion_filtro,
                               o.id AS opcion_id,
                               o.nombre AS opcion_nombre
                        FROM categoria c
                        JOIN opcion_categoria o ON o.categoria_id = c.id
                        ORDER BY c.id, o.nombre
                        """,
                rs -> {
                    CategoryResponse category = categories.computeIfAbsent(rs.getLong("categoria_id"),
                            id -> new CategoryResponse(
                                    id,
                                    readString(rs, "categoria_nombre"),
                                    FilterCombination.valueOf(readString(rs, "combinacion_filtro")),
                                    new ArrayList<>()));
                    category.opciones().add(new CategoryOptionResponse(
                            rs.getLong("opcion_id"),
                            rs.getString("opcion_nombre")));
                });
        return List.copyOf(categories.values());
    }

    public Optional<ClientOriginResponse> findClientOrigin(String email) {
        return jdbc.query("""
                        SELECT r.codigo AS residencia_codigo,
                               r.nombre AS residencia_nombre,
                               n.codigo AS nacionalidad_codigo,
                               n.nombre AS nacionalidad_nombre
                        FROM cliente c
                        JOIN usuario u ON u.id = c.id
                        LEFT JOIN pais r ON r.codigo = c.residencia_pais
                        LEFT JOIN pais n ON n.codigo = c.nacionalidad_pais
                        WHERE u.correo = :email
                        """,
                        new MapSqlParameterSource("email", email),
                        (rs, rowNum) -> new ClientOriginResponse(
                                country(rs, "residencia"),
                                country(rs, "nacionalidad")))
                .stream()
                .findFirst();
    }

    private String buildWhere(RecipeFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder("WHERE r.nombre ILIKE :pattern ESCAPE '!'\n");
        params.addValue("pattern", filter.pattern());

        if (filter.hasOrigin()) {
            List<String> origin = new ArrayList<>();
            if (!filter.countryCodes().isEmpty()) {
                origin.add("r.origen_pais IN (:countries)");
                params.addValue("countries", filter.countryCodes());
            }
            if (filter.municipalityId() != null) {
                origin.add("r.origen_municipio_id = :municipality");
                params.addValue("municipality", filter.municipalityId());
            }
            if (filter.continent() != null) {
                origin.add("p.continente = :continent");
                params.addValue("continent", filter.continent().databaseValue());
            }
            where.append("  AND (").append(String.join(" OR ", origin)).append(")\n");
        }
        if (filter.minRating() != null) {
            where.append("  AND r.valoracion_promedio >= :minRating\n");
            params.addValue("minRating", filter.minRating());
        }
        if (filter.hasPrice()) {
            where.append("  AND r.costo_estimado IS NOT NULL\n");
        }
        if (filter.minPrice() != null) {
            where.append("  AND r.costo_estimado >= :minPrice\n");
            params.addValue("minPrice", filter.minPrice());
        }
        if (filter.maxPrice() != null) {
            where.append("  AND r.costo_estimado <= :maxPrice\n");
            params.addValue("maxPrice", filter.maxPrice());
        }
        if (filter.maxTime() != null) {
            where.append("  AND r.tiempo_preparacion_min <= :maxTime\n");
            params.addValue("maxTime", filter.maxTime());
        }

        int index = 0;
        for (List<SelectedOption> options : filter.optionsByCategory().values()) {
            String idsParam = "options" + index;
            params.addValue(idsParam, options.stream().map(SelectedOption::id).toList());
            if (options.get(0).combination() == FilterCombination.TODAS) {
                String countParam = "optionCount" + index;
                params.addValue(countParam, options.size());
                where.append("  AND (SELECT count(*) FROM receta_opcion ro WHERE ro.receta_id = r.id AND ro.opcion_id IN (:")
                        .append(idsParam).append(")) = :").append(countParam).append('\n');
            } else {
                where.append("  AND EXISTS (SELECT 1 FROM receta_opcion ro WHERE ro.receta_id = r.id AND ro.opcion_id IN (:")
                        .append(idsParam).append("))\n");
            }
            index++;
        }
        return where.toString();
    }

    private RecipeCardResponse mapRecipe(ResultSet rs, int rowNum) throws SQLException {
        return new RecipeCardResponse(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getString("descripcion_corta"),
                rs.getString("imagen_url"),
                rs.getObject("tiempo_preparacion_min", Integer.class),
                rs.getBigDecimal("valoracion_promedio"),
                rs.getInt("numero_valoraciones"),
                rs.getBigDecimal("costo_estimado"),
                new CountryResponse(rs.getString("pais_codigo"), rs.getString("pais_nombre")));
    }

    private static CountryResponse country(ResultSet rs, String prefix) throws SQLException {
        String code = rs.getString(prefix + "_codigo");
        return code == null ? null : new CountryResponse(code, rs.getString(prefix + "_nombre"));
    }

    private static String readString(ResultSet rs, String column) {
        try {
            return rs.getString(column);
        } catch (SQLException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
