package com.feedyourhunger.backend.offer;

import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class OfferDetailTests {

    private static final String DETAIL_PATH = "/api/v1/offers/{id}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;
    private String prefix;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc, encoder);
        prefix = "Detalle-" + UUID.randomUUID();
        today = jdbc.queryForObject("SELECT current_date", LocalDate.class);
    }

    @Test
    void detail_isPublicAndShowsTheOfferWithTheShopAddress() throws Exception {
        long shop = shop("Despensa", "ACTIVO", "/img/logos/despensa.png");
        long lentils = ingredient("Lentejas", "ACTIVO");
        stock(shop, lentils, true);
        long offer = offer(shop, lentils, "1.59", today.plusDays(4), "VIGENTE", "/img/ofertas/lentejas.jpg");

        mvc.perform(get(DETAIL_PATH, offer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(offer))
                .andExpect(jsonPath("$.ingrediente.id").value(lentils))
                .andExpect(jsonPath("$.ingrediente.nombre").value(prefix + " Lentejas"))
                .andExpect(jsonPath("$.precioOfertado").value(1.59))
                .andExpect(jsonPath("$.unidadVenta").value("KILOGRAMO"))
                .andExpect(jsonPath("$.fechaFin").value(today.plusDays(4).toString()))
                .andExpect(jsonPath("$.imagenUrl").value("/img/ofertas/lentejas.jpg"))
                .andExpect(jsonPath("$.comercio.id").value(shop))
                .andExpect(jsonPath("$.comercio.nombre").value(prefix + " Despensa"))
                .andExpect(jsonPath("$.comercio.logoUrl").value("/img/logos/despensa.png"))
                .andExpect(jsonPath("$.comercio.direccion").value("Paseo Teruel 7, Zaragoza"))
                .andExpect(jsonPath("$.recetas", hasSize(0)));
    }

    @Test
    void detail_returns404WhenTheOfferIsNotVisible() throws Exception {
        long active = shop("Activo", "ACTIVO", null);
        long suspended = shop("Suspendido", "SUSPENDIDO", null);
        long closed = shop("Baja", "BAJA", null);
        long lentils = ingredient("Lentejas", "ACTIVO");
        long onion = ingredient("Cebolla", "ACTIVO");
        long chorizo = ingredient("Chorizo", "DESCONTINUADO");
        stock(active, lentils, true);
        stock(active, onion, false);
        stock(active, chorizo, true);
        stock(suspended, lentils, true);
        stock(closed, lentils, true);

        long[] hidden = {
                offer(active, lentils, "1.50", today.minusDays(1), "VIGENTE", null),
                offer(active, lentils, "1.50", today.minusDays(2), "VENCIDA", null),
                offer(active, lentils, "1.50", today.plusDays(5), "RETIRADA", null),
                offer(active, onion, "0.40", today.plusDays(5), "VIGENTE", null),
                offer(active, chorizo, "7.00", today.plusDays(5), "VIGENTE", null),
                offer(suspended, lentils, "1.50", today.plusDays(5), "VIGENTE", null),
                offer(closed, lentils, "1.50", today.plusDays(5), "VIGENTE", null),
                0
        };

        for (long offer : hidden) {
            mvc.perform(get(DETAIL_PATH, offer))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Esta oferta ya no está disponible."));
        }
    }

    @Test
    void detail_onTheLastDay_isStillVisible() throws Exception {
        long shop = shop("Despensa", "ACTIVO", null);
        long lentils = ingredient("Lentejas", "ACTIVO");
        stock(shop, lentils, true);
        long offer = offer(shop, lentils, "1.59", today, "VIGENTE", null);

        mvc.perform(get(DETAIL_PATH, offer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenUrl").doesNotExist())
                .andExpect(jsonPath("$.comercio.logoUrl").doesNotExist());
    }

    @Test
    void recommendedRecipes_alwaysContainTheOfferedIngredientAndAreAtMostSix() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long rice = ingredient("Arroz", "ACTIVO");
        long offer = visibleOffer(lentils);
        for (int i = 0; i < 7; i++) {
            addIngredient(recipe("Con lentejas " + i, "ES", null), lentils);
        }
        addIngredient(recipe("Solo arroz", "ES", null), rice);

        mvc.perform(get(DETAIL_PATH, offer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recetas", hasSize(6)))
                .andExpect(jsonPath("$.recetas[?(@.nombre == '" + prefix + " Solo arroz')]", hasSize(0)));
    }

    @Test
    void visitor_seesTheRecipesThatContainTheIngredientByTrend() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long offer = visibleOffer(lentils);
        long quiet = recipe("Tranquila", "PE", null);
        long trending = recipe("Tendencia", "ES", "9.5");
        addIngredient(quiet, lentils);
        addIngredient(trending, lentils);

        mvc.perform(get(DETAIL_PATH, offer))
                .andExpect(jsonPath("$.recetas", hasSize(2)))
                .andExpect(jsonPath("$.recetas[0].id").value(trending))
                .andExpect(jsonPath("$.recetas[0].pais.codigo").value("ES"))
                .andExpect(jsonPath("$.recetas[1].id").value(quiet));
    }

    @Test
    void client_seesFirstTheRecipesFromTheirNationalityAndResidence() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long offer = visibleOffer(lentils);
        long spanish = recipe("Española", "ES", "9.5");
        long peruvian = recipe("Peruana", "PE", null);
        long indian = recipe("India", "IN", "5.0");
        addIngredient(spanish, lentils);
        addIngredient(peruvian, lentils);
        addIngredient(indian, lentils);

        String email = accounts.createClient();
        jdbc.update("UPDATE cliente SET nacionalidad_pais = 'PE', residencia_pais = 'IN' WHERE id = ?", userId(email));
        Cookie[] cookies = loginAs(mvc, email);

        mvc.perform(get(DETAIL_PATH, offer).cookie(cookies))
                .andExpect(jsonPath("$.recetas", hasSize(3)))
                .andExpect(jsonPath("$.recetas[0].id").value(indian))
                .andExpect(jsonPath("$.recetas[1].id").value(peruvian))
                .andExpect(jsonPath("$.recetas[2].id").value(spanish));
    }

    @Test
    void client_withoutMatches_stillSeesTheRecipesThatContainTheIngredient() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long offer = visibleOffer(lentils);
        long spanish = recipe("Española", "ES", "9.5");
        long indian = recipe("India", "IN", null);
        addIngredient(spanish, lentils);
        addIngredient(indian, lentils);

        String email = accounts.createClient();
        jdbc.update("UPDATE cliente SET nacionalidad_pais = 'JP' WHERE id = ?", userId(email));
        Cookie[] cookies = loginAs(mvc, email);

        mvc.perform(get(DETAIL_PATH, offer).cookie(cookies))
                .andExpect(jsonPath("$.recetas", hasSize(2)))
                .andExpect(jsonPath("$.recetas[0].id").value(spanish))
                .andExpect(jsonPath("$.recetas[1].id").value(indian));
    }

    @Test
    void client_seesFirstTheRecipesThatMatchTheirTasteHistory() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long rice = ingredient("Arroz", "ACTIVO");
        long offer = visibleOffer(lentils);
        long trending = recipe("Tendencia", "ES", "9.5");
        long vegan = recipe("Vegana", "ES", null);
        addIngredient(trending, lentils);
        addIngredient(vegan, lentils);
        addOption(vegan, "Vegana");

        long likedRated = recipe("Valorada", "ES", null);
        long likedSaved = recipe("Guardada", "ES", null);
        addIngredient(likedRated, rice);
        addIngredient(likedSaved, rice);
        addOption(likedRated, "Vegana");
        addOption(likedSaved, "Vegana");

        String email = accounts.createClient();
        long clientId = userId(email);
        jdbc.update("INSERT INTO valoracion (cliente_id, receta_id, puntuacion) VALUES (?, ?, 5)", clientId, likedRated);
        jdbc.update("""
                INSERT INTO copia_personal_receta (cliente_id, receta_origen_id, nombre, procedimiento_personalizado)
                VALUES (?, ?, 'Copia', 'Paso uno.')""", clientId, likedSaved);
        Cookie[] cookies = loginAs(mvc, email);

        mvc.perform(get(DETAIL_PATH, offer))
                .andExpect(jsonPath("$.recetas[0].id").value(trending));

        mvc.perform(get(DETAIL_PATH, offer).cookie(cookies))
                .andExpect(jsonPath("$.recetas[0].id").value(vegan))
                .andExpect(jsonPath("$.recetas[1].id").value(trending));
    }

    @Test
    void lowRatings_doNotCountAsTaste() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long rice = ingredient("Arroz", "ACTIVO");
        long offer = visibleOffer(lentils);
        long trending = recipe("Tendencia", "ES", "9.5");
        long vegan = recipe("Vegana", "ES", null);
        addIngredient(trending, lentils);
        addIngredient(vegan, lentils);
        addOption(vegan, "Vegana");
        long disliked = recipe("No gustó", "ES", null);
        addIngredient(disliked, rice);
        addOption(disliked, "Vegana");

        String email = accounts.createClient();
        jdbc.update("INSERT INTO valoracion (cliente_id, receta_id, puntuacion) VALUES (?, ?, 2)", userId(email),
                disliked);
        Cookie[] cookies = loginAs(mvc, email);

        mvc.perform(get(DETAIL_PATH, offer).cookie(cookies))
                .andExpect(jsonPath("$.recetas[0].id").value(trending));
    }

    @Test
    void shopSession_seesTheSameRecipesAsAVisitor() throws Exception {
        long lentils = ingredient("Lentejas", "ACTIVO");
        long offer = visibleOffer(lentils);
        long quiet = recipe("Tranquila", "PE", null);
        long trending = recipe("Tendencia", "ES", "9.5");
        addIngredient(quiet, lentils);
        addIngredient(trending, lentils);
        Cookie[] cookies = loginAs(mvc, accounts.createShop("ACTIVO"));

        mvc.perform(get(DETAIL_PATH, offer).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recetas[0].id").value(trending))
                .andExpect(jsonPath("$.recetas[1].id").value(quiet));
    }

    private long visibleOffer(long ingredientId) {
        long shop = shop("Despensa", "ACTIVO", null);
        stock(shop, ingredientId, true);
        return offer(shop, ingredientId, "1.59", today.plusDays(4), "VIGENTE", null);
    }

    private long userId(String email) {
        return jdbc.queryForObject("SELECT id FROM usuario WHERE correo = ?", Long.class, email);
    }

    private long recipe(String name, String country, String trend) {
        return jdbc.queryForObject("""
                INSERT INTO receta (nombre, descripcion_corta, raciones, tiempo_preparacion_min, procedimiento,
                                    origen_pais, tendencia)
                VALUES (?, 'Descripción de prueba', 4, 30, 'Paso uno.', ?, ?)
                RETURNING id""", Long.class, prefix + " " + name, country, trend == null ? null : new BigDecimal(trend));
    }

    private void addIngredient(long recipeId, long ingredientId) {
        jdbc.update("""
                INSERT INTO receta_ingrediente (receta_id, ingrediente_id, cantidad, unidad)
                VALUES (?, ?, NULL, 'AL_GUSTO')""", recipeId, ingredientId);
    }

    private void addOption(long recipeId, String option) {
        jdbc.update("""
                INSERT INTO receta_opcion (receta_id, opcion_id)
                SELECT ?, o.id FROM opcion_categoria o
                JOIN categoria c ON c.id = o.categoria_id
                WHERE c.nombre = 'Dieta' AND o.nombre = ?""", recipeId, option);
    }

    private long ingredient(String name, String status) {
        return jdbc.queryForObject("""
                INSERT INTO ingrediente (nombre, unidad_venta_referencia, estado)
                VALUES (?, 'KILOGRAMO', ?) RETURNING id""", Long.class, prefix + " " + name, status);
    }

    private long shop(String name, String status, String logoUrl) {
        long id = jdbc.queryForObject(
                "INSERT INTO usuario (correo, contrasena_hash, rol) VALUES (?, 'x', 'COMERCIO') RETURNING id",
                Long.class, "detalle-" + UUID.randomUUID() + "@prueba.test");
        jdbc.update("""
                INSERT INTO comercio (id, nombre_comercio, direccion, ubicacion, estado, logo_url)
                VALUES (?, ?, 'Paseo Teruel 7, Zaragoza', ST_SetSRID(ST_MakePoint(-0.8891, 41.6488), 4326)::geography,
                        ?, ?)""",
                id, prefix + " " + name, status, logoUrl);
        return id;
    }

    private void stock(long shopId, long ingredientId, boolean available) {
        jdbc.update("""
                INSERT INTO disponibilidad_comercio (comercio_id, ingrediente_id, disponible, precio)
                VALUES (?, ?, ?, 2.00)""", shopId, ingredientId, available);
    }

    private long offer(long shopId, long ingredientId, String price, LocalDate endDate, String status,
                       String imageUrl) {
        return jdbc.queryForObject("""
                INSERT INTO oferta (comercio_id, ingrediente_id, precio_ofertado, fecha_fin, estado, imagen_url)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id""",
                Long.class, shopId, ingredientId, new BigDecimal(price), endDate, status, imageUrl);
    }
}
