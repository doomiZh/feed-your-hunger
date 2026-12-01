package com.feedyourhunger.backend.security;

import static com.feedyourhunger.backend.support.TestSessions.loginAs;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class RoleAuthorizationTests {

    private static final String ADMIN_PATH = "/api/v1/admin/x";
    private static final String SHOP_PATH = "/api/v1/shop/x";
    private static final String FORBIDDEN = "No tienes permiso para realizar esta acción";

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
    void adminArea_withoutSession_returnsUnauthorized() throws Exception {
        mvc.perform(get(ADMIN_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shopArea_withoutSession_returnsUnauthorized() throws Exception {
        mvc.perform(get(SHOP_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminArea_withAdministrator_passesSecurity() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createAdministrator());

        mvc.perform(get(ADMIN_PATH).cookie(cookies))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminArea_withClient_isForbidden() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get(ADMIN_PATH).cookie(cookies))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(FORBIDDEN));
    }

    @Test
    void adminArea_withShop_isForbidden() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createShop("ACTIVO"));

        mvc.perform(get(ADMIN_PATH).cookie(cookies))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(FORBIDDEN));
    }

    @Test
    void shopArea_withShop_passesSecurity() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createShop("ACTIVO"));

        mvc.perform(get(SHOP_PATH).cookie(cookies))
                .andExpect(status().isNotFound());
    }

    @Test
    void shopArea_withClient_isForbidden() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createClient());

        mvc.perform(get(SHOP_PATH).cookie(cookies))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(FORBIDDEN));
    }

    @Test
    void shopArea_withAdministrator_isForbidden() throws Exception {
        Cookie[] cookies = loginAs(mvc, accounts.createAdministrator());

        mvc.perform(get(SHOP_PATH).cookie(cookies))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(FORBIDDEN));
    }
}
