package com.feedyourhunger.backend.shop;

import static com.feedyourhunger.backend.support.TestSessions.login;
import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.FakeGeocodingClient;
import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class AdminShopTests {

    private static final String SHOPS_PATH = "/api/v1/admin/shops";
    private static final String ADDRESS = "C/ Predicadores 11, Zaragoza";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;
    private Cookie[] adminCookies;

    @BeforeEach
    void setUp() throws Exception {
        accounts = new TestAccounts(jdbc, encoder);
        adminCookies = loginAs(mvc, accounts.createAdministrator());
    }

    @Test
    void shops_withoutSession_areUnauthorized() throws Exception {
        mvc.perform(get(SHOPS_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shops_withClientSession_areForbidden() throws Exception {
        Cookie[] clientCookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get(SHOPS_PATH).cookie(clientCookies))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_returnsAPasswordThatWorksForLogin() throws Exception {
        String email = newEmail();

        String body = create(email, "Verduleria Arrabal", ADDRESS)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value(email))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        String password = JsonPath.read(body, "$.contrasenaGenerada");
        assertThat(password).hasSize(14);

        login(mvc, email, password)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("COMERCIO"))
                .andExpect(jsonPath("$.estadoComercio").value("ACTIVO"));
    }

    @Test
    void create_storesTheGeocodedLocation() throws Exception {
        long id = createShop(newEmail(), "Comercio con mapa", ADDRESS);

        mvc.perform(get(SHOPS_PATH + "/{id}", id).cookie(adminCookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitud").value(FakeGeocodingClient.LATITUDE))
                .andExpect(jsonPath("$.longitud").value(FakeGeocodingClient.LONGITUDE))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.logoUrl").doesNotExist());
    }

    @Test
    void create_withARepeatedEmail_isConflict() throws Exception {
        String email = newEmail();
        createShop(email, "Primer comercio", ADDRESS);

        create(email, "Segundo comercio", ADDRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.correo").exists());
    }

    @Test
    void create_withAnUnknownAddress_createsNothing() throws Exception {
        String email = newEmail();

        create(email, "Comercio sin mapa", FakeGeocodingClient.UNKNOWN_ADDRESS)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.direccion").exists());

        assertThat(countAccounts(email)).isZero();
    }

    @Test
    void create_withoutName_returnsTheFieldError() throws Exception {
        create(newEmail(), "   ", ADDRESS)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists());
    }

    @Test
    void list_showsTheShopAndTheTabCounters() throws Exception {
        String name = "Comercio " + UUID.randomUUID();
        createShop(newEmail(), name, ADDRESS);

        String body = listBody("");
        List<Map<String, Object>> shops = JsonPath.read(body, "$.comercios");
        long activos = ((Number) JsonPath.read(body, "$.activosYSuspendidos")).longValue();

        assertThat(shops).anySatisfy(shop -> assertThat(shop.get("nombre")).isEqualTo(name));
        assertThat(activos).isGreaterThanOrEqualTo(1);
    }

    @Test
    void list_filtersByName() throws Exception {
        String name = "Panaderia " + UUID.randomUUID();
        createShop(newEmail(), name, ADDRESS);
        createShop(newEmail(), "Otro comercio", ADDRESS);

        List<Map<String, Object>> shops = JsonPath.read(listBody("?buscar=" + name), "$.comercios");

        assertThat(shops).hasSize(1);
        assertThat(shops.get(0).get("nombre")).isEqualTo(name);
    }

    @Test
    void detail_withAnUnknownId_isNotFound() throws Exception {
        mvc.perform(get(SHOPS_PATH + "/{id}", 999999).cookie(adminCookies))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_changesTheNameAndKeepsTheEmail() throws Exception {
        String email = newEmail();
        long id = createShop(email, "Nombre viejo", ADDRESS);

        mvc.perform(patch(SHOPS_PATH + "/{id}", id)
                        .cookie(adminCookies)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Nombre nuevo","direccion":"%s"}""".formatted(ADDRESS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nombre nuevo"))
                .andExpect(jsonPath("$.correo").value(email));
    }

    @Test
    void suspend_andReactivate_changeTheStatus() throws Exception {
        long id = createShop(newEmail(), "Comercio a suspender", ADDRESS);

        changeStatus(id, "suspension")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("SUSPENDIDO"));

        changeStatus(id, "reactivation")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
    }

    @Test
    void suspend_twice_isConflict() throws Exception {
        long id = createShop(newEmail(), "Comercio ya suspendido", ADDRESS);

        changeStatus(id, "suspension").andExpect(status().isOk());
        changeStatus(id, "suspension").andExpect(status().isConflict());
    }

    @Test
    void deactivate_movesItToTheClosedTabAndBlocksLogin() throws Exception {
        String email = newEmail();
        String body = create(email, "Comercio de baja", ADDRESS)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        String password = JsonPath.read(body, "$.contrasenaGenerada");

        changeStatus(id, "deactivation")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("BAJA"));

        List<Map<String, Object>> closed = JsonPath.read(listBody("?estado=BAJA"), "$.comercios");
        assertThat(closed).anySatisfy(shop ->
                assertThat(((Number) shop.get("id")).longValue()).isEqualTo(id));

        login(mvc, email, password).andExpect(status().isForbidden());
    }

    @Test
    void update_ofAClosedShop_isConflict() throws Exception {
        long id = createShop(newEmail(), "Comercio cerrado", ADDRESS);
        changeStatus(id, "deactivation").andExpect(status().isOk());

        mvc.perform(patch(SHOPS_PATH + "/{id}", id)
                        .cookie(adminCookies)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Otro nombre","direccion":"%s"}""".formatted(ADDRESS)))
                .andExpect(status().isConflict());
    }

    @Test
    void uploadLogo_storesTheImageAndUpdatesTheShop() throws Exception {
        long id = createShop(newEmail(), "Comercio con logo", ADDRESS);
        MockMultipartFile file = new MockMultipartFile("archivo", "logo.png", MediaType.IMAGE_PNG_VALUE, pngBytes());

        String body = mvc.perform(multipart(SHOPS_PATH + "/{id}/logo", id)
                        .file(file)
                        .cookie(adminCookies)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        String logoUrl = JsonPath.read(body, "$.logoUrl");
        assertThat(logoUrl).startsWith("/img/comercios/").endsWith(".png");
    }

    @Test
    void uploadLogo_withAFileThatIsNotAnImage_isBadRequest() throws Exception {
        long id = createShop(newEmail(), "Comercio sin logo", ADDRESS);
        MockMultipartFile file = new MockMultipartFile("archivo", "logo.png", MediaType.IMAGE_PNG_VALUE,
                "esto no es una imagen".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart(SHOPS_PATH + "/{id}/logo", id)
                        .file(file)
                        .cookie(adminCookies)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.logo").exists());
    }

    private ResultActions create(String email, String name, String address) throws Exception {
        String body = """
                {"correo":"%s","nombre":"%s","direccion":"%s"}""".formatted(email, name, address);
        return mvc.perform(post(SHOPS_PATH)
                .cookie(adminCookies)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long createShop(String email, String name, String address) throws Exception {
        String body = create(email, name, address)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions changeStatus(long id, String action) throws Exception {
        return mvc.perform(post(SHOPS_PATH + "/{id}/{action}", id, action)
                .cookie(adminCookies)
                .with(csrf()));
    }

    private String listBody(String query) throws Exception {
        return mvc.perform(get(SHOPS_PATH + query).cookie(adminCookies))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private int countAccounts(String email) {
        return jdbc.queryForObject("SELECT count(*) FROM usuario WHERE correo = ?", Integer.class, email);
    }

    private String newEmail() {
        return "comercio-" + UUID.randomUUID() + "@prueba.test";
    }

    private byte[] pngBytes() {
        byte[] content = new byte[32];
        byte[] signature = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(signature, 0, content, 0, signature.length);
        return content;
    }
}
