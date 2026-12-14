package com.feedyourhunger.backend.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class RecipeDetailTests {

    private static final String DETAIL_PATH = "/api/v1/recipes/{id}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private RecipeFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new RecipeFixtures(jdbc);
    }

    @Test
    void detail_withoutSession_returnsAllTheFieldsOfTheRecipe() throws Exception {
        long id = fixtures.recipe("Tortilla");
        long zaragoza = jdbc.queryForObject(
                "SELECT id FROM municipio WHERE pais_codigo = 'ES' AND nombre = 'Zaragoza'", Long.class);
        jdbc.update("""
                UPDATE receta SET origen_municipio_id = ?, imagen_url = '/img/recetas/tortilla.webp',
                       valoracion_promedio = 4.60, numero_valoraciones = 128, costo_estimado = 6.40
                WHERE id = ?""", zaragoza, id);

        mvc.perform(get(DETAIL_PATH, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nombre").value(fixtures.name("Tortilla")))
                .andExpect(jsonPath("$.descripcionCorta").value("Descripción de prueba"))
                .andExpect(jsonPath("$.imagenUrl").value("/img/recetas/tortilla.webp"))
                .andExpect(jsonPath("$.raciones").value(4))
                .andExpect(jsonPath("$.tiempoPreparacionMin").value(30))
                .andExpect(jsonPath("$.procedimiento").value("Paso uno. Paso dos."))
                .andExpect(jsonPath("$.pais.codigo").value("ES"))
                .andExpect(jsonPath("$.pais.nombre").value("España"))
                .andExpect(jsonPath("$.municipio.id").value(zaragoza))
                .andExpect(jsonPath("$.municipio.nombre").value("Zaragoza"))
                .andExpect(jsonPath("$.valoracionPromedio").value(4.6))
                .andExpect(jsonPath("$.numeroValoraciones").value(128))
                .andExpect(jsonPath("$.costoEstimado").value(6.4));
    }

    @Test
    void detail_withoutMunicipalityRatingOrCost_returnsNulls() throws Exception {
        long id = fixtures.recipe("Sencilla");

        mvc.perform(get(DETAIL_PATH, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.municipio").doesNotExist())
                .andExpect(jsonPath("$.valoracionPromedio").doesNotExist())
                .andExpect(jsonPath("$.numeroValoraciones").value(0))
                .andExpect(jsonPath("$.costoEstimado").doesNotExist())
                .andExpect(jsonPath("$.similares").isEmpty());
    }

    @Test
    void detail_showsToTasteWithoutQuantityAndDiscontinuedIngredients() throws Exception {
        long id = fixtures.recipe("Lentejas");
        long lentils = fixtures.ingredient("Lentejas", "ACTIVO");
        long chorizo = fixtures.ingredient("Chorizo", "DESCONTINUADO");
        long salt = fixtures.ingredient("Sal", "ACTIVO");
        fixtures.addIngredient(id, salt, null, "AL_GUSTO");
        fixtures.addIngredient(id, lentils, "300", "GRAMO");
        fixtures.addIngredient(id, chorizo, "100", "GRAMO");

        mvc.perform(get(DETAIL_PATH, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredientes.length()").value(3))
                .andExpect(jsonPath("$.ingredientes[0].id").value(chorizo))
                .andExpect(jsonPath("$.ingredientes[0].cantidad").value(100))
                .andExpect(jsonPath("$.ingredientes[0].unidad").value("GRAMO"))
                .andExpect(jsonPath("$.ingredientes[0].estado").value("DESCONTINUADO"))
                .andExpect(jsonPath("$.ingredientes[1].nombre").value(fixtures.name("Lentejas")))
                .andExpect(jsonPath("$.ingredientes[1].estado").value("ACTIVO"))
                .andExpect(jsonPath("$.ingredientes[2].nombre").value(fixtures.name("Sal")))
                .andExpect(jsonPath("$.ingredientes[2].cantidad").doesNotExist())
                .andExpect(jsonPath("$.ingredientes[2].unidad").value("AL_GUSTO"));
    }

    @Test
    void detail_groupsTheOptionsByCategory() throws Exception {
        long id = fixtures.recipe("Agrupada");
        fixtures.addOption(id, "Dieta", "Vegetariana");
        fixtures.addOption(id, "Dieta", "Sin lactosa");
        fixtures.addOption(id, "Nivel de preparación", "Fácil");

        mvc.perform(get(DETAIL_PATH, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorias.length()").value(2))
                .andExpect(jsonPath("$.categorias[0].nombre").value("Dieta"))
                .andExpect(jsonPath("$.categorias[0].opciones[0].nombre").value("Sin lactosa"))
                .andExpect(jsonPath("$.categorias[0].opciones[1].nombre").value("Vegetariana"))
                .andExpect(jsonPath("$.categorias[1].nombre").value("Nivel de preparación"))
                .andExpect(jsonPath("$.categorias[1].opciones[0].nombre").value("Fácil"));
    }

    @Test
    void similar_returnsSixOrderedByMatches() throws Exception {
        long base = fixtures.recipe("Base");
        long[] ingredients = new long[9];
        for (int i = 0; i < ingredients.length; i++) {
            ingredients[i] = fixtures.ingredient("Ingrediente " + i, "ACTIVO");
            fixtures.addIngredient(base, ingredients[i], "1", "UNIDAD");
        }
        long[] candidates = new long[9];
        for (int shared = 1; shared <= 9; shared++) {
            candidates[shared - 1] = fixtures.recipe("Comparte " + shared);
            for (int i = 0; i < shared; i++) {
                fixtures.addIngredient(candidates[shared - 1], ingredients[i], "1", "UNIDAD");
            }
        }

        mvc.perform(get(DETAIL_PATH, base))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.similares.length()").value(6))
                .andExpect(jsonPath("$.similares[0].id").value(candidates[8]))
                .andExpect(jsonPath("$.similares[1].id").value(candidates[7]))
                .andExpect(jsonPath("$.similares[2].id").value(candidates[6]))
                .andExpect(jsonPath("$.similares[3].id").value(candidates[5]))
                .andExpect(jsonPath("$.similares[4].id").value(candidates[4]))
                .andExpect(jsonPath("$.similares[5].id").value(candidates[3]))
                .andExpect(jsonPath("$.similares[0].pais.nombre").value("España"));
    }

    @Test
    void similar_needsTwoIngredientsOrOneMainIngredientOption() throws Exception {
        long base = fixtures.recipe("Base");
        long shared = fixtures.ingredient("Compartido", "ACTIVO");
        fixtures.addIngredient(base, shared, "1", "UNIDAD");
        fixtures.addOption(base, "Ingrediente principal", "Edulcorantes");
        fixtures.addOption(base, "Dieta", "Keto");
        long oneIngredient = fixtures.recipe("Un ingrediente");
        fixtures.addIngredient(oneIngredient, shared, "1", "UNIDAD");
        long sameDiet = fixtures.recipe("Misma dieta");
        fixtures.addOption(sameDiet, "Dieta", "Keto");
        long sameMain = fixtures.recipe("Mismo principal");
        fixtures.addOption(sameMain, "Ingrediente principal", "Edulcorantes");

        mvc.perform(get(DETAIL_PATH, base))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.similares[?(@.id == " + sameMain + ")]").isNotEmpty())
                .andExpect(jsonPath("$.similares[?(@.id == " + oneIngredient + ")]").isEmpty())
                .andExpect(jsonPath("$.similares[?(@.id == " + sameDiet + ")]").isEmpty())
                .andExpect(jsonPath("$.similares[?(@.id == " + base + ")]").isEmpty());
    }

    @Test
    void detail_ofAMissingRecipe_isNotFound() throws Exception {
        mvc.perform(get(DETAIL_PATH, Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No encontramos esa receta."));
    }
}
