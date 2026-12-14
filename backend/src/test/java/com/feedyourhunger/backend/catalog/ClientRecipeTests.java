package com.feedyourhunger.backend.catalog;

import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class ClientRecipeTests {

    private static final String STATUS_PATH = "/api/v1/client/recipes/{id}";
    private static final String RATING_PATH = "/api/v1/client/recipes/{id}/rating";
    private static final String COPY_PATH = "/api/v1/client/recipes/{id}/copy";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;
    private RecipeFixtures fixtures;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc, encoder);
        fixtures = new RecipeFixtures(jdbc);
    }

    @Test
    void status_withoutRatingOrCopy_returnsNulls() throws Exception {
        long recipe = fixtures.recipe("Nueva");
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get(STATUS_PATH, recipe).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valoracion").doesNotExist())
                .andExpect(jsonPath("$.copiaId").doesNotExist());
    }

    @Test
    void rate_acceptsOneAndFiveAndRejectsZeroAndSix() throws Exception {
        long recipe = fixtures.recipe("Límites");
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        rate(cookies, recipe, 1).andExpect(status().isOk());
        rate(cookies, recipe, 5).andExpect(status().isOk());
        rate(cookies, recipe, 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.puntuacion").value("Elige una puntuación de 1 a 5"));
        rate(cookies, recipe, 6)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.puntuacion").value("Elige una puntuación de 1 a 5"));
    }

    @Test
    void rate_keepsOneRatingPerClientAndRecalculatesTheAverage() throws Exception {
        long recipe = fixtures.recipe("Promedio");
        String emailA = accounts.createClient();
        Cookie[] clientA = loginAs(mvc, emailA);
        Cookie[] clientB = loginAs(mvc, accounts.createClient());

        rate(clientA, recipe, 4).andExpect(jsonPath("$.valoracionPromedio").value(4.0));
        rate(clientA, recipe, 2)
                .andExpect(jsonPath("$.puntuacion").value(2))
                .andExpect(jsonPath("$.numeroValoraciones").value(1));
        rate(clientB, recipe, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntuacion").value(5))
                .andExpect(jsonPath("$.valoracionPromedio").value(3.5))
                .andExpect(jsonPath("$.numeroValoraciones").value(2));

        Integer ratingsOfA = jdbc.queryForObject(
                "SELECT count(*) FROM valoracion WHERE cliente_id = ? AND receta_id = ?",
                Integer.class, fixtures.clientId(emailA), recipe);
        assertEquals(1, ratingsOfA);
        mvc.perform(get(STATUS_PATH, recipe).cookie(clientA))
                .andExpect(jsonPath("$.valoracion").value(2));
        mvc.perform(get("/api/v1/recipes/{id}", recipe))
                .andExpect(jsonPath("$.valoracionPromedio").value(3.5))
                .andExpect(jsonPath("$.numeroValoraciones").value(2));
    }

    @Test
    void save_createsACopyWithIngredientsAndTheSecondTimeReturnsTheSameOne() throws Exception {
        long recipe = fixtures.recipe("Guardada");
        long ingredient = fixtures.ingredient("Patata", "ACTIVO");
        long salt = fixtures.ingredient("Sal", "ACTIVO");
        fixtures.addIngredient(recipe, ingredient, "600", "GRAMO");
        fixtures.addIngredient(recipe, salt, null, "AL_GUSTO");
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        String body = save(cookies, recipe)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.creada").value(true))
                .andReturn().getResponse().getContentAsString();
        long copyId = JsonPath.parse(body).read("$.copiaId", Long.class);

        save(cookies, recipe)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creada").value(false))
                .andExpect(jsonPath("$.copiaId").value(copyId));
        mvc.perform(get(STATUS_PATH, recipe).cookie(cookies))
                .andExpect(jsonPath("$.copiaId").value(copyId));

        assertEquals(fixtures.name("Guardada"), jdbc.queryForObject(
                "SELECT nombre FROM copia_personal_receta WHERE id = ?", String.class, copyId));
        assertEquals("Paso uno. Paso dos.", jdbc.queryForObject(
                "SELECT procedimiento_personalizado FROM copia_personal_receta WHERE id = ?", String.class, copyId));
        assertEquals(2, jdbc.queryForObject(
                "SELECT count(*) FROM copia_ingrediente WHERE copia_id = ?", Integer.class, copyId));
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM copia_personal_receta WHERE receta_origen_id = ?", Integer.class, recipe));
    }

    @Test
    void actions_onAMissingRecipe_areNotFound() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get(STATUS_PATH, Long.MAX_VALUE).cookie(cookies))
                .andExpect(status().isNotFound());
        rate(cookies, Long.MAX_VALUE, 3)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No encontramos esa receta."));
        save(cookies, Long.MAX_VALUE)
                .andExpect(status().isNotFound());
    }

    @Test
    void actions_withoutSession_areUnauthorized() throws Exception {
        long recipe = fixtures.recipe("Visitante");

        mvc.perform(get(STATUS_PATH, recipe))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(COPY_PATH, recipe).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actions_withShopSession_areForbidden() throws Exception {
        long recipe = fixtures.recipe("Comercio");
        Cookie[] cookies = loginAs(mvc, accounts.createShop("ACTIVO"));

        rate(cookies, recipe, 3).andExpect(status().isForbidden());
        save(cookies, recipe).andExpect(status().isForbidden());
    }

    private ResultActions rate(Cookie[] cookies, long recipe, int score) throws Exception {
        return mvc.perform(put(RATING_PATH, recipe)
                .cookie(cookies)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"puntuacion\":" + score + "}"));
    }

    private ResultActions save(Cookie[] cookies, long recipe) throws Exception {
        return mvc.perform(post(COPY_PATH, recipe)
                .cookie(cookies)
                .with(csrf()));
    }
}
