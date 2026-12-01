package com.feedyourhunger.backend.security;

import static com.feedyourhunger.backend.support.TestRequests.fromNewAddress;
import static com.feedyourhunger.backend.support.TestSessions.login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class RateLimitTests {

    private static final String UNKNOWN_EMAIL = "no-existe@prueba.test";

    @Autowired
    private MockMvc mvc;

    @Test
    void eleventhLoginFromTheSameAddress_returnsTooManyRequests() throws Exception {
        RequestPostProcessor address = fromNewAddress();

        for (int i = 0; i < 10; i++) {
            login(mvc, UNKNOWN_EMAIL, TestAccounts.PASSWORD, address)
                    .andExpect(status().isUnauthorized());
        }

        login(mvc, UNKNOWN_EMAIL, TestAccounts.PASSWORD, address)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.detail").value("Demasiadas peticiones. Inténtalo de nuevo en un minuto."));
    }

    @Test
    void limit_isPerAddress() throws Exception {
        RequestPostProcessor exhausted = fromNewAddress();
        for (int i = 0; i < 11; i++) {
            login(mvc, UNKNOWN_EMAIL, TestAccounts.PASSWORD, exhausted);
        }

        login(mvc, UNKNOWN_EMAIL, TestAccounts.PASSWORD, fromNewAddress())
                .andExpect(status().isUnauthorized());
    }

    @Test
    void limit_onlyAppliesToLoginRequests() throws Exception {
        RequestPostProcessor address = fromNewAddress();

        for (int i = 0; i < 12; i++) {
            mvc.perform(get("/api/v1/auth/me").with(address))
                    .andExpect(status().isUnauthorized());
        }
    }
}
