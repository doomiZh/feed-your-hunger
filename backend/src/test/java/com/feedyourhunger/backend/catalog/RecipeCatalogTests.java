package com.feedyourhunger.backend.catalog;

import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class RecipeCatalogTests {

    private static final String RECIPES_PATH = "/api/v1/recipes";
    private static final String COUNTRIES_PATH = "/api/v1/recipes/countries";
    private static final String CATEGORIES_PATH = "/api/v1/categories";
    private static final String CLIENT_ORIGIN_PATH = "/api/v1/client/origin";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;
    private String prefix;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc, encoder);
        prefix = "Receta-" + UUID.randomUUID();
    }

    @Test
    void list_withoutSession_returnsTheCatalogInPagesOfFifty() throws Exception {
        mvc.perform(get(RECIPES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanoPagina").value(50))
                .andExpect(jsonPath("$.recetas").isArray());
    }

    @Test
    void list_showsTheCardDataOfARecipe() throws Exception {
        long id = recipe("A").country("PE").time(25).rating("4.80", 214).cost("11.20").save();

        search("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].id").value(id))
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " A"))
                .andExpect(jsonPath("$.recetas[0].descripcionCorta").value("Descripción de prueba"))
                .andExpect(jsonPath("$.recetas[0].tiempoPreparacionMin").value(25))
                .andExpect(jsonPath("$.recetas[0].valoracionPromedio").value(4.8))
                .andExpect(jsonPath("$.recetas[0].numeroValoraciones").value(214))
                .andExpect(jsonPath("$.recetas[0].costoEstimado").value(11.2))
                .andExpect(jsonPath("$.recetas[0].pais.codigo").value("PE"))
                .andExpect(jsonPath("$.recetas[0].pais.nombre").value("Perú"));
    }

    @Test
    void list_withoutCostOrRating_returnsNulls() throws Exception {
        recipe("A").save();

        search("")
                .andExpect(jsonPath("$.recetas[0].costoEstimado").doesNotExist())
                .andExpect(jsonPath("$.recetas[0].valoracionPromedio").doesNotExist())
                .andExpect(jsonPath("$.recetas[0].numeroValoraciones").value(0));
    }

    @Test
    void list_isSortedByTrendWithRecipesWithoutTrendLast() throws Exception {
        recipe("Sin tendencia").save();
        recipe("Poca").trend("1.0000").save();
        recipe("Mucha").trend("9.5000").save();

        search("")
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " Mucha"))
                .andExpect(jsonPath("$.recetas[1].nombre").value(prefix + " Poca"))
                .andExpect(jsonPath("$.recetas[2].nombre").value(prefix + " Sin tendencia"));
    }

    @Test
    void list_isLoadedInPagesOfFifty() throws Exception {
        for (int i = 0; i < 51; i++) {
            recipe(String.format("%02d", i)).save();
        }

        search("")
                .andExpect(jsonPath("$.total").value(51))
                .andExpect(jsonPath("$.recetas.length()").value(50));
        search("&pagina=1")
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.recetas.length()").value(1));
    }

    @Test
    void optionsOfAnAnyCategory_returnRecipesWithAnyOfThem() throws Exception {
        long legumes = option("Ingrediente principal", "Legumbres");
        long vegetables = option("Ingrediente principal", "Verduras y hortalizas");
        recipe("Lentejas").options(legumes).save();
        recipe("Pisto").options(vegetables).save();
        recipe("Flan").save();

        search("&opcion=" + legumes + "&opcion=" + vegetables)
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void optionsOfAnAllCategory_returnOnlyRecipesWithAllOfThem() throws Exception {
        long vegan = option("Dieta", "Vegana");
        long glutenFree = option("Dieta", "Sin gluten");
        recipe("Ambas").options(vegan, glutenFree).save();
        recipe("Solo vegana").options(vegan).save();

        search("&opcion=" + vegan + "&opcion=" + glutenFree)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " Ambas"));
    }

    @Test
    void optionsOfDifferentCategories_mustAllBeMet() throws Exception {
        long vegan = option("Dieta", "Vegana");
        long easy = option("Nivel de preparación", "Fácil");
        recipe("Vegana fácil").options(vegan, easy).save();
        recipe("Solo vegana").options(vegan).save();
        recipe("Solo fácil").options(easy).save();

        search("&opcion=" + vegan + "&opcion=" + easy)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " Vegana fácil"));
    }

    @Test
    void minimumRatingAndMaximumTime_includeTheLimits() throws Exception {
        recipe("Entra").rating("4.00", 3).time(30).save();
        recipe("Valoración baja").rating("3.99", 3).time(30).save();
        recipe("Tiempo alto").rating("4.00", 3).time(31).save();

        search("&valoracionMin=4&tiempoMax=30")
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " Entra"));
    }

    @Test
    void priceRange_excludesRecipesWithoutEstimatedCost() throws Exception {
        recipe("Barata").cost("2.00").save();
        recipe("Cara").cost("9.00").save();
        recipe("Sin costo").save();

        search("&precioMin=0&precioMax=8")
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " Barata"));
    }

    @Test
    void countries_matchAnyOfThem() throws Exception {
        recipe("España").country("ES").save();
        recipe("Perú").country("PE").save();
        recipe("Italia").country("IT").save();

        search("&pais=ES&pais=pe")
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void continent_returnsTheRecipesOfItsCountries() throws Exception {
        recipe("España").country("ES").save();
        recipe("México").country("MX").save();

        search("&continente=EUROPA")
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].pais.codigo").value("ES"));
        search("&continente=AMERICA_DEL_NORTE")
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].pais.codigo").value("MX"));
    }

    @Test
    void municipality_returnsOnlyItsRecipes() throws Exception {
        long zaragoza = jdbc.queryForObject(
                "SELECT id FROM municipio WHERE pais_codigo = 'ES' AND nombre = 'Zaragoza'", Long.class);
        recipe("Migas").country("ES").municipality(zaragoza).save();
        recipe("Gazpacho").country("ES").save();

        search("&municipio=" + zaragoza)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.recetas[0].nombre").value(prefix + " Migas"));
    }

    @Test
    void list_withAnInvalidMinimumRating_isBadRequest() throws Exception {
        mvc.perform(get(RECIPES_PATH + "?valoracionMin=6"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.valoracionMin").value("La valoración mínima va de 1 a 5"));
    }

    @Test
    void countries_withoutSession_returnOnlyCountriesWithRecipes() throws Exception {
        recipe("Nueva Zelanda").country("NZ").save();

        mvc.perform(get(COUNTRIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == 'NZ')].continente").value("OCEANIA"))
                .andExpect(jsonPath("$[?(@.codigo == 'ES')].nombre").value("España"))
                .andExpect(jsonPath("$[?(@.codigo == 'IS')]").isEmpty());
    }

    @Test
    void categories_withoutSession_returnTheirCombinationAndOptions() throws Exception {
        mvc.perform(get(CATEGORIES_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nombre == 'Dieta')].combinacion").value("TODAS"))
                .andExpect(jsonPath("$[?(@.nombre == 'Ingrediente principal')].combinacion").value("ALGUNA"))
                .andExpect(jsonPath("$[?(@.nombre == 'Dieta')].opciones[*].nombre").value(
                        hasItems("Vegana", "Sin gluten")));
    }

    @Test
    void clientOrigin_returnsResidenceAndNationality() throws Exception {
        String email = accounts.createClient();
        jdbc.update("""
                UPDATE cliente SET residencia_pais = 'ES', nacionalidad_pais = 'PE'
                WHERE id = (SELECT id FROM usuario WHERE correo = ?)""", email);
        Cookie[] cookies = loginAs(mvc, email);

        mvc.perform(get(CLIENT_ORIGIN_PATH).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residencia.codigo").value("ES"))
                .andExpect(jsonPath("$.residencia.nombre").value("España"))
                .andExpect(jsonPath("$.nacionalidad.codigo").value("PE"))
                .andExpect(jsonPath("$.nacionalidad.nombre").value("Perú"));
    }

    @Test
    void clientOrigin_withoutProfileData_returnsNulls() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get(CLIENT_ORIGIN_PATH).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.residencia").doesNotExist())
                .andExpect(jsonPath("$.nacionalidad").doesNotExist());
    }

    @Test
    void clientOrigin_withoutSession_isUnauthorized() throws Exception {
        mvc.perform(get(CLIENT_ORIGIN_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientOrigin_withShopSession_isForbidden() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createShop("ACTIVO"));

        mvc.perform(get(CLIENT_ORIGIN_PATH).cookie(cookies))
                .andExpect(status().isForbidden());
    }

    private ResultActions search(String query) throws Exception {
        return mvc.perform(get(RECIPES_PATH + "?buscar=" + prefix + query));
    }

    private long option(String category, String name) {
        return jdbc.queryForObject("""
                SELECT o.id FROM opcion_categoria o
                JOIN categoria c ON c.id = o.categoria_id
                WHERE c.nombre = ? AND o.nombre = ?""", Long.class, category, name);
    }

    private RecipeBuilder recipe(String suffix) {
        return new RecipeBuilder(prefix + " " + suffix);
    }

    private final class RecipeBuilder {

        private final String name;
        private String country = "ES";
        private Long municipality;
        private Integer time;
        private BigDecimal rating;
        private int ratings;
        private BigDecimal cost;
        private BigDecimal trend;
        private long[] options = new long[0];

        private RecipeBuilder(String name) {
            this.name = name;
        }

        RecipeBuilder country(String value) {
            country = value;
            return this;
        }

        RecipeBuilder municipality(long value) {
            municipality = value;
            return this;
        }

        RecipeBuilder time(int value) {
            time = value;
            return this;
        }

        RecipeBuilder rating(String value, int count) {
            rating = new BigDecimal(value);
            ratings = count;
            return this;
        }

        RecipeBuilder cost(String value) {
            cost = new BigDecimal(value);
            return this;
        }

        RecipeBuilder trend(String value) {
            trend = new BigDecimal(value);
            return this;
        }

        RecipeBuilder options(long... values) {
            options = values;
            return this;
        }

        long save() {
            long id = jdbc.queryForObject("""
                    INSERT INTO receta (nombre, descripcion_corta, tiempo_preparacion_min, procedimiento,
                                        origen_pais, origen_municipio_id, valoracion_promedio,
                                        numero_valoraciones, costo_estimado, tendencia)
                    VALUES (?, 'Descripción de prueba', ?, 'Procedimiento de prueba', ?, ?, ?, ?, ?, ?)
                    RETURNING id""",
                    Long.class, name, time, country, municipality, rating, ratings, cost, trend);
            for (long option : options) {
                jdbc.update("INSERT INTO receta_opcion (receta_id, opcion_id) VALUES (?, ?)", id, option);
            }
            return id;
        }
    }
}
