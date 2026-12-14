package com.feedyourhunger.backend.catalog;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

final class RecipeFixtures {

    private final JdbcTemplate jdbc;
    private final String prefix = "Ficha-" + UUID.randomUUID();

    RecipeFixtures(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    String name(String suffix) {
        return prefix + " " + suffix;
    }

    long recipe(String suffix) {
        return jdbc.queryForObject("""
                INSERT INTO receta (nombre, descripcion_corta, raciones, tiempo_preparacion_min, procedimiento, origen_pais)
                VALUES (?, 'Descripción de prueba', 4, 30, 'Paso uno. Paso dos.', 'ES')
                RETURNING id""", Long.class, name(suffix));
    }

    long ingredient(String suffix, String status) {
        return jdbc.queryForObject("""
                INSERT INTO ingrediente (nombre, unidad_venta_referencia, estado)
                VALUES (?, 'KILOGRAMO', ?) RETURNING id""", Long.class, name(suffix), status);
    }

    void addIngredient(long recipeId, long ingredientId, String quantity, String unit) {
        jdbc.update("""
                INSERT INTO receta_ingrediente (receta_id, ingrediente_id, cantidad, unidad)
                VALUES (?, ?, ?, ?)""",
                recipeId, ingredientId, quantity == null ? null : new BigDecimal(quantity), unit);
    }

    void addOption(long recipeId, String category, String option) {
        jdbc.update("""
                INSERT INTO receta_opcion (receta_id, opcion_id)
                SELECT ?, o.id FROM opcion_categoria o
                JOIN categoria c ON c.id = o.categoria_id
                WHERE c.nombre = ? AND o.nombre = ?""", recipeId, category, option);
    }

    long clientId(String email) {
        return jdbc.queryForObject("SELECT id FROM usuario WHERE correo = ?", Long.class, email);
    }
}
