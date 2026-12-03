package com.feedyourhunger.backend.auth;

import static com.feedyourhunger.backend.support.TestRequests.fromNewAddress;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import jakarta.servlet.http.Cookie;
import java.util.Map;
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
class AuthRegisterTests {

    private static final String EMAIL_ALREADY_REGISTERED =
            "Este correo ya está registrado. ¿Quieres iniciar sesión?";
    private static final String PASSWORD = "ClaveDePrueba-2026";
    private static final String NAME = "Diego Prueba";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    private TestAccounts accounts;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc, encoder);
    }

    @Test
    void register_withValidData_createsTheClientAndStartsTheSession() throws Exception {
        String email = newEmail();

        Cookie[] cookies = register(body(NAME, email, PASSWORD, true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value(email))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.estadoComercio").doesNotExist())
                .andExpect(jsonPath("$.inactividadMaxSegundos").value(300))
                .andReturn()
                .getResponse()
                .getCookies();

        Map<String, Object> client = clientOf(email);
        assertThat(client.get("nombre")).isEqualTo(NAME);
        assertThat(client.get("fecha_consentimiento")).isNotNull();
        assertThat(client.get("nacionalidad_pais")).isNull();
        assertThat(client.get("residencia_pais")).isNull();
        assertThat(client.get("residencia_municipio_id")).isNull();

        mvc.perform(get("/api/v1/auth/me").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(email));
    }

    @Test
    void register_storesTheHashedPassword_andAllowsLogin() throws Exception {
        String email = newEmail();

        register(body(NAME, email, PASSWORD, true)).andExpect(status().isCreated());

        String hash = jdbc.queryForObject(
                "SELECT contrasena_hash FROM usuario WHERE correo = ?", String.class, email);
        assertThat(hash).isNotEqualTo(PASSWORD).startsWith("$2");
        assertThat(encoder.matches(PASSWORD, hash)).isTrue();
    }

    @Test
    void register_normalizesTheEmailAndTheName() throws Exception {
        String email = newEmail();

        register(body("  " + NAME + "  ", "  " + email.toUpperCase() + " ", PASSWORD, true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value(email));

        assertThat(clientOf(email).get("nombre")).isEqualTo(NAME);
    }

    @Test
    void register_withAnExistingEmail_returnsConflictWithTheFieldError() throws Exception {
        String email = accounts.createClient();

        register(body(NAME, email, PASSWORD, true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(EMAIL_ALREADY_REGISTERED))
                .andExpect(jsonPath("$.errores.correo").value(EMAIL_ALREADY_REGISTERED));

        assertThat(countOfUsersWith(email)).isEqualTo(1);
    }

    @Test
    void register_withAShortPassword_returnsTheRemainingLength() throws Exception {
        register(body(NAME, newEmail(), "Corta1", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasena")
                        .value("Te falta: al menos 10 caracteres (tienes 6)."));
    }

    @Test
    void register_withACommonPassword_returnsTheFieldError() throws Exception {
        register(body(NAME, newEmail(), "qwertyuiop", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasena")
                        .value("Esta contraseña es demasiado común. Elige otra."));
    }

    @Test
    void register_withoutConsent_returnsTheFieldError() throws Exception {
        String email = newEmail();

        register(body(NAME, email, PASSWORD, false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.consentimiento")
                        .value("Debes aceptar el tratamiento de tus datos para crear la cuenta."));

        assertThat(countOfUsersWith(email)).isZero();
    }

    @Test
    void register_withoutName_returnsTheFieldError() throws Exception {
        register(body("   ", newEmail(), PASSWORD, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("Escribe tu nombre."));
    }

    @Test
    void register_withAnInvalidEmail_returnsTheFieldError() throws Exception {
        register(body(NAME, "correo-sin-arroba", PASSWORD, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").value("Escribe un correo válido."));
    }

    @Test
    void register_withAValidLocation_savesIt() throws Exception {
        Map<String, Object> municipality = firstMunicipality();
        long municipalityId = ((Number) municipality.get("id")).longValue();
        String country = countryCodeOf(municipality);
        String email = newEmail();

        register(bodyWithLocation(email, country, country, municipalityId))
                .andExpect(status().isCreated());

        Map<String, Object> client = clientOf(email);
        assertThat(countryCodeOf(client, "nacionalidad_pais")).isEqualTo(country);
        assertThat(countryCodeOf(client, "residencia_pais")).isEqualTo(country);
        assertThat(((Number) client.get("residencia_municipio_id")).longValue()).isEqualTo(municipalityId);
    }

    @Test
    void register_withAMunicipalityAndNoCountry_returnsBadRequest() throws Exception {
        long municipalityId = ((Number) firstMunicipality().get("id")).longValue();
        String email = newEmail();

        register(bodyWithLocation(email, null, null, municipalityId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.residenciaMunicipioId")
                        .value("Elige primero el país de residencia."));

        assertThat(countOfUsersWith(email)).isZero();
    }

    @Test
    void register_withAMunicipalityFromAnotherCountry_returnsBadRequest() throws Exception {
        Map<String, Object> municipality = firstMunicipality();
        long municipalityId = ((Number) municipality.get("id")).longValue();
        String otherCountry = anotherCountryThan(countryCodeOf(municipality));
        String email = newEmail();

        register(bodyWithLocation(email, null, otherCountry, municipalityId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.residenciaMunicipioId")
                        .value("Selecciona un municipio de la lista."));

        assertThat(countOfUsersWith(email)).isZero();
    }

    @Test
    void register_withAnUnknownCountry_returnsBadRequest() throws Exception {
        String email = newEmail();

        register(bodyWithLocation(email, null, "ZZ", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.residenciaPais").value("Selecciona un país de la lista."));

        assertThat(countOfUsersWith(email)).isZero();
    }

    @Test
    void register_withoutCsrfToken_returnsForbidden() throws Exception {
        String email = newEmail();

        mvc.perform(post("/api/v1/auth/register")
                        .with(fromNewAddress())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(NAME, email, PASSWORD, true)))
                .andExpect(status().isForbidden());

        assertThat(countOfUsersWith(email)).isZero();
    }

    @Test
    void eleventhRegisterFromTheSameAddress_returnsTooManyRequests() throws Exception {
        RequestPostProcessor address = fromNewAddress();

        for (int i = 0; i < 10; i++) {
            registerFrom(address, body(NAME, newEmail(), PASSWORD, false))
                    .andExpect(status().isBadRequest());
        }

        registerFrom(address, body(NAME, newEmail(), PASSWORD, false))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail")
                        .value("Demasiadas peticiones. Inténtalo de nuevo en un minuto."));
    }

    private ResultActions register(String body) throws Exception {
        return registerFrom(fromNewAddress(), body);
    }

    private ResultActions registerFrom(RequestPostProcessor address, String body) throws Exception {
        return mvc.perform(post("/api/v1/auth/register")
                .with(csrf())
                .with(address)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String body(String nombre, String correo, String contrasena, boolean consentimiento) {
        return """
                {"nombre":"%s","correo":"%s","contrasena":"%s","consentimiento":%s}"""
                .formatted(nombre, correo, contrasena, consentimiento);
    }

    private String bodyWithLocation(String correo, String nacionalidad, String pais, Long municipio) {
        return """
                {"nombre":"%s","correo":"%s","contrasena":"%s","consentimiento":true,\
                "nacionalidadPais":%s,"residenciaPais":%s,"residenciaMunicipioId":%s}"""
                .formatted(NAME, correo, PASSWORD, quoted(nacionalidad), quoted(pais),
                        municipio == null ? "null" : municipio.toString());
    }

    private String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    private String newEmail() {
        return "registro-" + UUID.randomUUID() + "@prueba.test";
    }

    private Map<String, Object> clientOf(String email) {
        return jdbc.queryForMap("""
                SELECT c.nombre, c.fecha_consentimiento, c.nacionalidad_pais,
                       c.residencia_pais, c.residencia_municipio_id
                FROM cliente c JOIN usuario u ON u.id = c.id
                WHERE u.correo = ?""", email);
    }

    private int countOfUsersWith(String email) {
        return jdbc.queryForObject("SELECT count(*) FROM usuario WHERE correo = ?", Integer.class, email);
    }

    private Map<String, Object> firstMunicipality() {
        return jdbc.queryForMap("SELECT id, pais_codigo FROM municipio ORDER BY id LIMIT 1");
    }

    private String anotherCountryThan(String countryCode) {
        return jdbc.queryForObject(
                "SELECT codigo FROM pais WHERE codigo <> ? ORDER BY codigo LIMIT 1",
                String.class, countryCode).strip();
    }

    private String countryCodeOf(Map<String, Object> row) {
        return countryCodeOf(row, "pais_codigo");
    }

    private String countryCodeOf(Map<String, Object> row, String column) {
        Object value = row.get(column);
        return value == null ? null : value.toString().strip();
    }
}
