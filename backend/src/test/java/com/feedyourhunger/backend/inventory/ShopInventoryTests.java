package com.feedyourhunger.backend.inventory;

import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class ShopInventoryTests {

    private static final String INVENTORY_PATH = "/api/v1/shop/inventory";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;
    private String shopEmail;
    private long shopId;
    private Cookie[] shopCookies;

    @BeforeEach
    void setUp() throws Exception {
        accounts = new TestAccounts(jdbc, encoder);
        shopEmail = accounts.createShop("ACTIVO");
        shopId = shopIdOf(shopEmail);
        shopCookies = loginAs(mvc, shopEmail);
    }

    @Test
    void inventory_withoutSession_isUnauthorized() throws Exception {
        mvc.perform(get(INVENTORY_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inventory_withAdministratorSession_isForbidden() throws Exception {
        Cookie[] adminCookies = loginAs(mvc, accounts.createAdministrator());

        mvc.perform(get(INVENTORY_PATH).cookie(adminCookies))
                .andExpect(status().isForbidden());
    }

    @Test
    void list_showsTheShopAndAnUndeclaredIngredient() throws Exception {
        String name = newIngredientName();
        createIngredient(name, "ACTIVO");

        list("?buscar=" + name)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercio.nombre").value("Comercio de prueba"))
                .andExpect(jsonPath("$.comercio.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.ingredientes[0].nombre").value(name))
                .andExpect(jsonPath("$.ingredientes[0].unidad").value("KILOGRAMO"))
                .andExpect(jsonPath("$.ingredientes[0].disponible").value(false))
                .andExpect(jsonPath("$.ingredientes[0].precio").doesNotExist())
                .andExpect(jsonPath("$.ingredientes[0].fechaActualizacion").doesNotExist());
    }

    @Test
    void list_isLoadedInPagesOfTwenty() throws Exception {
        list("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamanoPagina").value(20))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.ingredientes.length()").value(20));
    }

    @Test
    void update_marksAvailableWithPriceAndUpdatesTheShopDate() throws Exception {
        long ingredientId = createIngredient(newIngredientName(), "ACTIVO");

        update(ingredientId, "{\"disponible\":true,\"precio\":1.79}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingrediente.disponible").value(true))
                .andExpect(jsonPath("$.ingrediente.precio").value(1.79))
                .andExpect(jsonPath("$.ingrediente.fechaActualizacion").exists())
                .andExpect(jsonPath("$.fechaUltimaActualizacion").exists());

        assertThat(jdbc.queryForObject(
                "SELECT fecha_ultima_actualizacion IS NOT NULL FROM comercio WHERE id = ?",
                Boolean.class, shopId)).isTrue();
    }

    @Test
    void update_availableWithoutPrice_returnsThePriceError() throws Exception {
        long ingredientId = createIngredient(newIngredientName(), "ACTIVO");

        update(ingredientId, "{\"disponible\":true,\"precio\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.precio")
                        .value("Indica el precio para marcarlo como disponible"));

        assertThat(countDeclarations(ingredientId)).isZero();
    }

    @Test
    void update_withANegativePrice_isBadRequest() throws Exception {
        long ingredientId = createIngredient(newIngredientName(), "ACTIVO");

        update(ingredientId, "{\"disponible\":true,\"precio\":-0.01}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.precio").exists());
    }

    @Test
    void update_withAZeroPrice_isAccepted() throws Exception {
        long ingredientId = createIngredient(newIngredientName(), "ACTIVO");

        update(ingredientId, "{\"disponible\":true,\"precio\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingrediente.precio").value(0.0));
    }

    @Test
    void update_ofADiscontinuedIngredient_isConflict() throws Exception {
        long ingredientId = createIngredient(newIngredientName(), "DESCONTINUADO");

        update(ingredientId, "{\"disponible\":true,\"precio\":2.00}")
                .andExpect(status().isConflict());

        assertThat(countDeclarations(ingredientId)).isZero();
    }

    @Test
    void update_ofAnUnknownIngredient_isNotFound() throws Exception {
        update(999999, "{\"disponible\":false,\"precio\":null}")
                .andExpect(status().isNotFound());
    }

    @Test
    void update_notAvailable_keepsTheLastPrice() throws Exception {
        long ingredientId = createIngredient(newIngredientName(), "ACTIVO");
        update(ingredientId, "{\"disponible\":true,\"precio\":2.50}").andExpect(status().isOk());

        update(ingredientId, "{\"disponible\":false,\"precio\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingrediente.disponible").value(false))
                .andExpect(jsonPath("$.ingrediente.precio").value(2.5));
    }

    @Test
    void list_onlyAvailable_showsOnlyTheAvailableOnes() throws Exception {
        String prefix = "Filtro " + UUID.randomUUID();
        long available = createIngredient(prefix + " A", "ACTIVO");
        createIngredient(prefix + " B", "ACTIVO");
        update(available, "{\"disponible\":true,\"precio\":1.00}").andExpect(status().isOk());

        list("?soloDisponibles=true&buscar=" + prefix)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.ingredientes[0].nombre").value(prefix + " A"));
    }

    @Test
    void list_showsTheEndDateOfTheCurrentOffer() throws Exception {
        String name = newIngredientName();
        long ingredientId = createIngredient(name, "ACTIVO");
        update(ingredientId, "{\"disponible\":true,\"precio\":1.79}").andExpect(status().isOk());
        jdbc.update("""
                INSERT INTO oferta (comercio_id, ingrediente_id, precio_ofertado, fecha_fin, estado)
                VALUES (?, ?, 1.50, current_date + 3, 'VIGENTE'),
                       (?, ?, 1.40, current_date - 1, 'VIGENTE')""",
                shopId, ingredientId, shopId, ingredientId);
        String expected = jdbc.queryForObject("SELECT (current_date + 3)::text", String.class);

        list("?buscar=" + name)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredientes[0].ofertaVigenteHasta").value(expected));
    }

    @Test
    void list_doesNotShowTheInventoryOfAnotherShop() throws Exception {
        String name = newIngredientName();
        long ingredientId = createIngredient(name, "ACTIVO");
        long otherShopId = shopIdOf(accounts.createShop("ACTIVO"));
        jdbc.update("""
                INSERT INTO disponibilidad_comercio (comercio_id, ingrediente_id, disponible, precio)
                VALUES (?, ?, true, 3.00)""", otherShopId, ingredientId);

        list("?buscar=" + name)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredientes[0].disponible").value(false))
                .andExpect(jsonPath("$.ingredientes[0].precio").doesNotExist());
    }

    @Test
    void suspendedShop_canStillManageItsInventory() throws Exception {
        String email = accounts.createShop("SUSPENDIDO");
        Cookie[] cookies = loginAs(mvc, email);
        long ingredientId = createIngredient(newIngredientName(), "ACTIVO");

        mvc.perform(get(INVENTORY_PATH).cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comercio.estado").value("SUSPENDIDO"));

        mvc.perform(put(INVENTORY_PATH + "/{id}", ingredientId)
                        .cookie(cookies)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disponible\":true,\"precio\":1.00}"))
                .andExpect(status().isOk());
    }

    @Test
    void deactivatedShop_withAnOpenSession_isForbidden() throws Exception {
        jdbc.update("UPDATE comercio SET estado = 'BAJA' WHERE id = ?", shopId);

        list("").andExpect(status().isForbidden());
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(INVENTORY_PATH + query).cookie(shopCookies));
    }

    private ResultActions update(long ingredientId, String body) throws Exception {
        return mvc.perform(put(INVENTORY_PATH + "/{id}", ingredientId)
                .cookie(shopCookies)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long createIngredient(String name, String status) {
        return jdbc.queryForObject("""
                INSERT INTO ingrediente (nombre, unidad_venta_referencia, estado)
                VALUES (?, 'KILOGRAMO', ?) RETURNING id""", Long.class, name, status);
    }

    private long shopIdOf(String email) {
        return jdbc.queryForObject("SELECT id FROM usuario WHERE correo = ?", Long.class, email);
    }

    private int countDeclarations(long ingredientId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM disponibilidad_comercio WHERE comercio_id = ? AND ingrediente_id = ?",
                Integer.class, shopId, ingredientId);
    }

    private String newIngredientName() {
        return "Ingrediente " + UUID.randomUUID();
    }
}
