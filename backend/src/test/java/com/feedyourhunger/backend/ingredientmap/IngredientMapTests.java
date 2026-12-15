package com.feedyourhunger.backend.ingredientmap;

import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.FakeGeocodingClient;
import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import com.feedyourhunger.backend.support.TestRequests;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class IngredientMapTests {

    private static final double LATITUDE = 40.4168;
    private static final double LONGITUDE = -3.7038;
    private static final double METERS_PER_DEGREE = 111_195;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;
    private String prefix;
    private long recipeId;
    private long lentils;
    private long onion;
    private long chorizo;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc, encoder);
        prefix = "Mapa-" + UUID.randomUUID();
        recipeId = jdbc.queryForObject("""
                INSERT INTO receta (nombre, raciones, procedimiento, origen_pais)
                VALUES (?, 4, 'Paso uno.', 'ES') RETURNING id""", Long.class, prefix + " Lentejas");
        lentils = ingredient("Lentejas", "KILOGRAMO", "ACTIVO", "300", "GRAMO");
        onion = ingredient("Cebolla", "UNIDAD", "ACTIVO", "1", "UNIDAD");
        chorizo = ingredient("Chorizo", "KILOGRAMO", "DESCONTINUADO", "100", "GRAMO");
    }

    @Test
    void map_isPublicAndShowsOnlyShopsInsideTheRadius() throws Exception {
        long near = shop("Cerca", 4900, "ACTIVO");
        long far = shop("Lejos", 5100, "ACTIVO");
        stock(near, lentils, "1.95");
        stock(far, lentils, "1.50");

        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receta.id").value(recipeId))
                .andExpect(jsonPath("$.radioKm").value(5))
                .andExpect(jsonPath("$.radiosKm", hasSize(4)))
                .andExpect(jsonPath("$.comercios", hasSize(1)))
                .andExpect(jsonPath("$.comercios[0].id").value(near))
                .andExpect(jsonPath("$.comercios[0].numero").value(1))
                .andExpect(jsonPath("$.comercios[0].nombre").value(prefix + " Cerca"))
                .andExpect(jsonPath("$.comercios[0].precios[0].precio").value(1.95))
                .andExpect(jsonPath("$.comercios[0].precios[0].unidadVenta").value("KILOGRAMO"))
                .andExpect(jsonPath("$.ingredientes[2].nombre").value(prefix + " Lentejas"))
                .andExpect(jsonPath("$.ingredientes[2].comercios", hasSize(1)));
    }

    @Test
    void largerRadius_includesTheFartherShop() throws Exception {
        long near = shop("Cerca", 4900, "ACTIVO");
        long far = shop("Lejos", 5100, "ACTIVO");
        stock(near, lentils, "1.95");
        stock(far, lentils, "1.50");

        map("&radioKm=7")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.radioKm").value(7))
                .andExpect(jsonPath("$.comercios", hasSize(2)))
                .andExpect(jsonPath("$.comercios[0].id").value(near))
                .andExpect(jsonPath("$.comercios[1].id").value(far))
                .andExpect(jsonPath("$.comercios[1].numero").value(2))
                .andExpect(jsonPath("$.ingredientes[2].comercios[0].comercioId").value(far))
                .andExpect(jsonPath("$.ingredientes[2].comercios[0].precio").value(1.50));
    }

    @Test
    void suspendedAndDeactivatedShops_areHidden() throws Exception {
        long suspended = shop("Suspendido", 500, "SUSPENDIDO");
        long deactivated = shop("Baja", 600, "BAJA");
        stock(suspended, lentils, "1.00");
        stock(deactivated, lentils, "1.00");

        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercios", hasSize(0)))
                .andExpect(jsonPath("$.ingredientesLocalizados").value(0));
    }

    @Test
    void discontinuedIngredient_isNotLocatable() throws Exception {
        long active = shop("Activo", 300, "ACTIVO");
        stock(active, lentils, "2.00");
        stock(active, onion, "0.40");
        jdbc.update("UPDATE ingrediente SET estado = 'ACTIVO' WHERE id = ?", chorizo);
        stock(active, chorizo, "9.00");
        jdbc.update("UPDATE ingrediente SET estado = 'DESCONTINUADO' WHERE id = ?", chorizo);

        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredientesLocalizables").value(2))
                .andExpect(jsonPath("$.ingredientesLocalizados").value(2))
                .andExpect(jsonPath("$.ingredientes[1].estado").value("DESCONTINUADO"))
                .andExpect(jsonPath("$.ingredientes[1].comercios", hasSize(0)))
                .andExpect(jsonPath("$.comercios[0].precios", hasSize(2)))
                .andExpect(jsonPath("$.comercios[0].reuneTodos").value(true))
                .andExpect(jsonPath("$.comerciosCompletos").value(1));
    }

    @Test
    void shopWithSomeIngredients_doesNotGatherAll() throws Exception {
        long complete = shop("Completo", 900, "ACTIVO");
        long partial = shop("Parcial", 200, "ACTIVO");
        stock(complete, lentils, "2.10");
        stock(complete, onion, "0.50");
        stock(partial, lentils, "1.95");

        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercios[0].id").value(partial))
                .andExpect(jsonPath("$.comercios[0].reuneTodos").value(false))
                .andExpect(jsonPath("$.comercios[1].id").value(complete))
                .andExpect(jsonPath("$.comercios[1].reuneTodos").value(true))
                .andExpect(jsonPath("$.comerciosCompletos").value(1))
                .andExpect(jsonPath("$.ingredientes[2].comercios[0].comercioId").value(partial))
                .andExpect(jsonPath("$.ingredientes[2].comercios[1].comercioId").value(complete));
    }

    @Test
    void unavailableIngredient_isNotShown() throws Exception {
        long shop = shop("Agotado", 300, "ACTIVO");
        jdbc.update("""
                INSERT INTO disponibilidad_comercio (comercio_id, ingrediente_id, disponible, precio)
                VALUES (?, ?, false, 1.00)""", shop, lentils);

        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercios", hasSize(0)));
    }

    @Test
    void oldInventory_isShownWithItsDate() throws Exception {
        long shop = shop("Antiguo", 300, "ACTIVO");
        stock(shop, lentils, "1.95");
        jdbc.update("UPDATE comercio SET fecha_ultima_actualizacion = now() - interval '60 days' WHERE id = ?",
                shop);

        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercios[0].id").value(shop))
                .andExpect(jsonPath("$.comercios[0].fechaUltimaActualizacion").exists());
    }

    @Test
    void noShopsNearby_returnsAnEmptyMap() throws Exception {
        map("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercios", hasSize(0)))
                .andExpect(jsonPath("$.ingredientesLocalizados").value(0))
                .andExpect(jsonPath("$.comerciosCompletos").value(0))
                .andExpect(jsonPath("$.ingredientes", hasSize(3)));
    }

    @Test
    void invalidRadius_isRejected() throws Exception {
        map("&radioKm=4")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.radioKm").value("Elige un radio de 3, 5, 7 o 10 km"));
    }

    @Test
    void missingCoordinates_areRejected() throws Exception {
        mvc.perform(get("/api/v1/recipes/{id}/shops", recipeId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.latitud").value("Indica la latitud"))
                .andExpect(jsonPath("$.errores.longitud").value("Indica la longitud"));
    }

    @Test
    void unknownRecipe_isNotFound() throws Exception {
        mvc.perform(get("/api/v1/recipes/{id}/shops?latitud=40&longitud=-3", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No encontramos esa receta."));
    }

    @Test
    void residence_ofClientWithMunicipality_isReturned() throws Exception {
        String email = accounts.createClient();
        jdbc.update("""
                UPDATE cliente SET residencia_pais = 'ES',
                       residencia_municipio_id = (SELECT id FROM municipio WHERE nombre = 'Zaragoza' AND pais_codigo = 'ES')
                WHERE id = (SELECT id FROM usuario WHERE correo = ?)""", email);
        Cookie[] cookies = loginAs(mvc, email);

        mvc.perform(get("/api/v1/client/residence").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.municipio").value("Zaragoza"))
                .andExpect(jsonPath("$.latitud").isNumber())
                .andExpect(jsonPath("$.longitud").isNumber());
    }

    @Test
    void residence_ofClientWithoutMunicipality_isEmpty() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get("/api/v1/client/residence").cookie(cookies))
                .andExpect(status().isNoContent());
    }

    @Test
    void residence_withoutSession_isUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/client/residence"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void locationSearch_isPublicAndReturnsCoordinates() throws Exception {
        search("Delicias, Zaragoza")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitud").value(FakeGeocodingClient.LATITUDE))
                .andExpect(jsonPath("$.longitud").value(FakeGeocodingClient.LONGITUDE));
    }

    @Test
    void locationSearch_withUnknownAddress_isRejected() throws Exception {
        search(FakeGeocodingClient.UNKNOWN_ADDRESS)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.direccion").exists());
    }

    @Test
    void locationSearch_isRateLimited() throws Exception {
        RequestPostProcessor address = TestRequests.fromNewAddress();
        for (int i = 0; i < 10; i++) {
            search("Delicias, Zaragoza", address).andExpect(status().isOk());
        }
        search("Delicias, Zaragoza", address).andExpect(status().isTooManyRequests());
    }

    private ResultActions map(String extraQuery) throws Exception {
        return mvc.perform(get("/api/v1/recipes/{id}/shops?latitud={lat}&longitud={lon}" + extraQuery,
                recipeId, LATITUDE, LONGITUDE));
    }

    private ResultActions search(String address) throws Exception {
        return search(address, TestRequests.fromNewAddress());
    }

    private ResultActions search(String address,
                                 RequestPostProcessor from)
            throws Exception {
        return mvc.perform(post("/api/v1/locations/search")
                .with(csrf())
                .with(from)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"direccion\":\"%s\"}".formatted(address)));
    }

    private long ingredient(String name, String saleUnit, String status, String quantity, String unit) {
        long id = jdbc.queryForObject("""
                INSERT INTO ingrediente (nombre, unidad_venta_referencia, estado)
                VALUES (?, ?, ?) RETURNING id""", Long.class, prefix + " " + name, saleUnit, status);
        jdbc.update("""
                INSERT INTO receta_ingrediente (receta_id, ingrediente_id, cantidad, unidad)
                VALUES (?, ?, ?, ?)""", recipeId, id, new BigDecimal(quantity), unit);
        return id;
    }

    private long shop(String name, double metersNorth, String status) {
        long id = jdbc.queryForObject(
                "INSERT INTO usuario (correo, contrasena_hash, rol) VALUES (?, 'x', 'COMERCIO') RETURNING id",
                Long.class, "mapa-" + UUID.randomUUID() + "@prueba.test");
        jdbc.update("""
                INSERT INTO comercio (id, nombre_comercio, direccion, ubicacion, estado, fecha_ultima_actualizacion)
                VALUES (?, ?, 'Calle del mapa 1', ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography, ?, now())""",
                id, prefix + " " + name, LONGITUDE, LATITUDE + metersNorth / METERS_PER_DEGREE, status);
        return id;
    }

    private void stock(long shopId, long ingredientId, String price) {
        jdbc.update("""
                INSERT INTO disponibilidad_comercio (comercio_id, ingrediente_id, disponible, precio)
                VALUES (?, ?, true, ?)""", shopId, ingredientId, new BigDecimal(price));
    }
}
