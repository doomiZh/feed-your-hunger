package com.feedyourhunger.backend.offer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class OfferTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OfferExpirationTask expirationTask;

    @Autowired
    private OfferService offerService;

    private String prefix;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM oferta");
        prefix = "Oferta-" + UUID.randomUUID();
        today = jdbc.queryForObject("SELECT current_date", LocalDate.class);
    }

    @Test
    void offers_arePublicAndShowTheCardData() throws Exception {
        long shop = shop("Frutería", "ACTIVO", "/img/logos/fruteria.png");
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        long offer = offer(shop, tomato, "1.95", today.plusDays(3), "VIGENTE", "/img/ofertas/tomate.jpg");

        mvc.perform(get("/api/v1/offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orden").value("TERMINA_ANTES"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanoPagina").value(20))
                .andExpect(jsonPath("$.ofertas", hasSize(1)))
                .andExpect(jsonPath("$.ofertas[0].id").value(offer))
                .andExpect(jsonPath("$.ofertas[0].ingrediente.id").value(tomato))
                .andExpect(jsonPath("$.ofertas[0].ingrediente.nombre").value(prefix + " Tomate"))
                .andExpect(jsonPath("$.ofertas[0].precioOfertado").value(1.95))
                .andExpect(jsonPath("$.ofertas[0].unidadVenta").value("KILOGRAMO"))
                .andExpect(jsonPath("$.ofertas[0].fechaFin").value(today.plusDays(3).toString()))
                .andExpect(jsonPath("$.ofertas[0].imagenUrl").value("/img/ofertas/tomate.jpg"))
                .andExpect(jsonPath("$.ofertas[0].comercio.id").value(shop))
                .andExpect(jsonPath("$.ofertas[0].comercio.nombre").value(prefix + " Frutería"))
                .andExpect(jsonPath("$.ofertas[0].comercio.logoUrl").value("/img/logos/fruteria.png"));
    }

    @Test
    void offerWithoutProductImage_returnsNullImage() throws Exception {
        long shop = shop("Mercado", "ACTIVO", null);
        long rice = ingredient("Arroz", "KILOGRAMO", "ACTIVO");
        stock(shop, rice, true, "1.20");
        offer(shop, rice, "0.99", today.plusDays(1), "VIGENTE", null);

        mvc.perform(get("/api/v1/offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ofertas[0].imagenUrl").doesNotExist())
                .andExpect(jsonPath("$.ofertas[0].comercio.logoUrl").doesNotExist());
    }

    @Test
    void offers_hideEveryOfferThatBreaksAVisibilityCondition() throws Exception {
        long active = shop("Activo", "ACTIVO", null);
        long suspended = shop("Suspendido", "SUSPENDIDO", null);
        long closed = shop("Baja", "BAJA", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        long onion = ingredient("Cebolla", "UNIDAD", "ACTIVO");
        long chorizo = ingredient("Chorizo", "KILOGRAMO", "DESCONTINUADO");
        stock(active, tomato, true, "2.40");
        stock(active, onion, false, "0.50");
        stock(active, chorizo, true, "9.00");
        stock(suspended, tomato, true, "2.30");
        stock(closed, tomato, true, "2.20");

        long visible = offer(active, tomato, "1.95", today.plusDays(2), "VIGENTE", null);
        offer(active, tomato, "1.50", today.minusDays(1), "VIGENTE", null);
        offer(active, tomato, "1.60", today.minusDays(2), "VENCIDA", null);
        offer(active, tomato, "1.70", today.plusDays(5), "RETIRADA", null);
        offer(active, onion, "0.40", today.plusDays(5), "VIGENTE", null);
        offer(active, chorizo, "7.00", today.plusDays(5), "VIGENTE", null);
        offer(suspended, tomato, "1.80", today.plusDays(5), "VIGENTE", null);
        offer(closed, tomato, "1.85", today.plusDays(5), "VIGENTE", null);

        mvc.perform(get("/api/v1/offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.ofertas", hasSize(1)))
                .andExpect(jsonPath("$.ofertas[0].id").value(visible));
    }

    @Test
    void offerOnTheLastDay_isStillVisible() throws Exception {
        long shop = shop("Frutería", "ACTIVO", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        long offer = offer(shop, tomato, "1.95", today, "VIGENTE", null);

        mvc.perform(get("/api/v1/offers"))
                .andExpect(jsonPath("$.ofertas", hasSize(1)))
                .andExpect(jsonPath("$.ofertas[0].id").value(offer));
    }

    @Test
    void offerOnAnIngredientMarkedUnavailable_disappearsAtOnce() throws Exception {
        long shop = shop("Frutería", "ACTIVO", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        offer(shop, tomato, "1.95", today.plusDays(3), "VIGENTE", null);

        jdbc.update("UPDATE disponibilidad_comercio SET disponible = false WHERE comercio_id = ? AND ingrediente_id = ?",
                shop, tomato);

        mvc.perform(get("/api/v1/offers"))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.ofertas", hasSize(0)));
    }

    @Test
    void offers_endSoonestFirstByDefault() throws Exception {
        long shop = shop("Frutería", "ACTIVO", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        long onion = ingredient("Cebolla", "UNIDAD", "ACTIVO");
        long rice = ingredient("Arroz", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        stock(shop, onion, true, "0.50");
        stock(shop, rice, true, "1.20");
        long later = offer(shop, tomato, "1.95", today.plusDays(9), "VIGENTE", null);
        long soonest = offer(shop, onion, "0.40", today.plusDays(1), "VIGENTE", null);
        long middle = offer(shop, rice, "0.99", today.plusDays(4), "VIGENTE", null);

        mvc.perform(get("/api/v1/offers"))
                .andExpect(jsonPath("$.ofertas[0].id").value(soonest))
                .andExpect(jsonPath("$.ofertas[1].id").value(middle))
                .andExpect(jsonPath("$.ofertas[2].id").value(later));
    }

    @Test
    void offers_canBeSortedByPriceInBothDirections() throws Exception {
        long shop = shop("Frutería", "ACTIVO", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        long onion = ingredient("Cebolla", "UNIDAD", "ACTIVO");
        long rice = ingredient("Arroz", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        stock(shop, onion, true, "0.50");
        stock(shop, rice, true, "1.20");
        long expensive = offer(shop, tomato, "1.95", today.plusDays(1), "VIGENTE", null);
        long cheap = offer(shop, onion, "0.40", today.plusDays(4), "VIGENTE", null);
        long middle = offer(shop, rice, "0.99", today.plusDays(9), "VIGENTE", null);

        mvc.perform(get("/api/v1/offers").param("orden", "PRECIO_DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orden").value("PRECIO_DESC"))
                .andExpect(jsonPath("$.ofertas[0].id").value(expensive))
                .andExpect(jsonPath("$.ofertas[1].id").value(middle))
                .andExpect(jsonPath("$.ofertas[2].id").value(cheap));

        mvc.perform(get("/api/v1/offers").param("orden", "PRECIO_ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orden").value("PRECIO_ASC"))
                .andExpect(jsonPath("$.ofertas[0].id").value(cheap))
                .andExpect(jsonPath("$.ofertas[1].id").value(middle))
                .andExpect(jsonPath("$.ofertas[2].id").value(expensive));
    }

    @Test
    void offers_arePagedInBlocksOfTwenty() throws Exception {
        long shop = shop("Mercado", "ACTIVO", null);
        for (int i = 0; i < 21; i++) {
            long ingredient = ingredient("Producto " + i, "UNIDAD", "ACTIVO");
            stock(shop, ingredient, true, "3.00");
            offer(shop, ingredient, "2.00", today.plusDays(i + 1), "VIGENTE", null);
        }

        mvc.perform(get("/api/v1/offers"))
                .andExpect(jsonPath("$.total").value(21))
                .andExpect(jsonPath("$.ofertas", hasSize(20)));

        mvc.perform(get("/api/v1/offers").param("pagina", "1"))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.ofertas", hasSize(1)))
                .andExpect(jsonPath("$.ofertas[0].ingrediente.nombre").value(prefix + " Producto 20"));
    }

    @Test
    void offers_rejectAnUnknownSortOrANegativePage() throws Exception {
        mvc.perform(get("/api/v1/offers").param("orden", "NOMBRE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.orden").value("Elige un orden válido"));

        mvc.perform(get("/api/v1/offers").param("pagina", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.pagina").value("La página no puede ser negativa"));
    }

    @Test
    void expirationTask_expiresOnlyOffersWhoseLastDayHasPassed() {
        long shop = shop("Frutería", "ACTIVO", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        long yesterday = offer(shop, tomato, "1.50", today.minusDays(1), "VIGENTE", null);
        long lastDay = offer(shop, tomato, "1.60", today, "VIGENTE", null);
        long tomorrow = offer(shop, tomato, "1.70", today.plusDays(1), "VIGENTE", null);
        long withdrawn = offer(shop, tomato, "1.80", today.minusDays(3), "RETIRADA", null);

        expirationTask.expireOutdatedOffers();

        assertThat(offerStatus(yesterday)).isEqualTo("VENCIDA");
        assertThat(offerStatus(lastDay)).isEqualTo("VIGENTE");
        assertThat(offerStatus(tomorrow)).isEqualTo("VIGENTE");
        assertThat(offerStatus(withdrawn)).isEqualTo("RETIRADA");
    }

    @Test
    void expirationTask_changesNothingWhenRunTwice() {
        long shop = shop("Frutería", "ACTIVO", null);
        long tomato = ingredient("Tomate", "KILOGRAMO", "ACTIVO");
        stock(shop, tomato, true, "2.40");
        offer(shop, tomato, "1.50", today.minusDays(1), "VIGENTE", null);
        offer(shop, tomato, "1.70", today.plusDays(1), "VIGENTE", null);

        assertThat(offerService.expireOutdatedOffers()).isEqualTo(1);
        assertThat(offerService.expireOutdatedOffers()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM oferta WHERE estado = 'VIGENTE'", Integer.class))
                .isEqualTo(1);
    }

    private String offerStatus(long offerId) {
        return jdbc.queryForObject("SELECT estado FROM oferta WHERE id = ?", String.class, offerId);
    }

    private long ingredient(String name, String saleUnit, String status) {
        return jdbc.queryForObject("""
                INSERT INTO ingrediente (nombre, unidad_venta_referencia, estado)
                VALUES (?, ?, ?) RETURNING id""", Long.class, prefix + " " + name, saleUnit, status);
    }

    private long shop(String name, String status, String logoUrl) {
        long id = jdbc.queryForObject(
                "INSERT INTO usuario (correo, contrasena_hash, rol) VALUES (?, 'x', 'COMERCIO') RETURNING id",
                Long.class, "oferta-" + UUID.randomUUID() + "@prueba.test");
        jdbc.update("""
                INSERT INTO comercio (id, nombre_comercio, direccion, ubicacion, estado, logo_url)
                VALUES (?, ?, 'Calle de las ofertas 1', ST_SetSRID(ST_MakePoint(-3.7038, 40.4168), 4326)::geography, ?, ?)""",
                id, prefix + " " + name, status, logoUrl);
        return id;
    }

    private void stock(long shopId, long ingredientId, boolean available, String price) {
        jdbc.update("""
                INSERT INTO disponibilidad_comercio (comercio_id, ingrediente_id, disponible, precio)
                VALUES (?, ?, ?, ?)""", shopId, ingredientId, available, new BigDecimal(price));
    }

    private long offer(long shopId, long ingredientId, String price, LocalDate endDate, String status,
                       String imageUrl) {
        return jdbc.queryForObject("""
                INSERT INTO oferta (comercio_id, ingrediente_id, precio_ofertado, fecha_fin, estado, imagen_url)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id""",
                Long.class, shopId, ingredientId, new BigDecimal(price), endDate, status, imageUrl);
    }
}
