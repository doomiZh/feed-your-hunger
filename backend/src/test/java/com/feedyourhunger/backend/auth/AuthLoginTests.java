package com.feedyourhunger.backend.auth;

import static com.feedyourhunger.backend.support.TestRequests.fromNewAddress;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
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
class AuthLoginTests {

    private static final String BAD_CREDENTIALS = "Correo o contraseña incorrectos";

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
    void login_withValidCredentials_returnsSession() throws Exception {
        String email = accounts.createClient();

        login(email, TestAccounts.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(email))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.estadoComercio").doesNotExist())
                .andExpect(jsonPath("$.inactividadMaxSegundos").value(300));
    }

    @Test
    void login_withEmailInUpperCaseAndSpaces_normalizesIt() throws Exception {
        String email = accounts.createClient();

        login("  " + email.toUpperCase() + " ", TestAccounts.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(email));
    }

    @Test
    void login_withWrongPassword_returnsGenericUnauthorized() throws Exception {
        String email = accounts.createClient();

        login(email, "otra-clave-distinta")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(BAD_CREDENTIALS));
    }

    @Test
    void login_withUnknownEmail_returnsTheSameUnauthorizedAsWrongPassword() throws Exception {
        login("no-existe@prueba.test", TestAccounts.PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(BAD_CREDENTIALS));
    }

    @Test
    void login_withSuspendedShop_isAllowedAndReportsStatus() throws Exception {
        String email = accounts.createShop("SUSPENDIDO");

        login(email, TestAccounts.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("COMERCIO"))
                .andExpect(jsonPath("$.estadoComercio").value("SUSPENDIDO"));
    }

    @Test
    void login_withDeactivatedShop_isForbidden() throws Exception {
        String email = accounts.createShop("BAJA");

        login(email, TestAccounts.PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail")
                        .value("La cuenta del comercio está dada de baja. Contacta con el administrador."));
    }

    @Test
    void login_withDeactivatedShopAndWrongPassword_doesNotRevealTheDeactivation() throws Exception {
        String email = accounts.createShop("BAJA");

        login(email, "otra-clave-distinta")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(BAD_CREDENTIALS));
    }

    @Test
    void me_withoutSession_returnsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Debes iniciar sesión"));
    }

    @Test
    void me_withSessionFromLogin_returnsTheSameAccount() throws Exception {
        String email = accounts.createClient();
        Cookie[] cookies = login(email, TestAccounts.PASSWORD).andReturn().getResponse().getCookies();

        mvc.perform(get("/api/v1/auth/me").cookie(cookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(email))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
    }

    @Test
    void logout_invalidatesTheSession() throws Exception {
        String email = accounts.createClient();
        Cookie[] cookies = login(email, TestAccounts.PASSWORD).andReturn().getResponse().getCookies();

        mvc.perform(post("/api/v1/auth/logout").with(csrf()).cookie(cookies))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").cookie(cookies))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions login(String email, String password) throws Exception {
        String body = """
                {"correo":"%s","contrasena":"%s"}""".formatted(email, password);
        return mvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .with(fromNewAddress())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
