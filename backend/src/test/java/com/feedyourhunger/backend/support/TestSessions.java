package com.feedyourhunger.backend.support;

import static com.feedyourhunger.backend.support.TestRequests.fromNewAddress;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

public final class TestSessions {

    private TestSessions() {
    }

    public static Cookie[] loginAs(MockMvc mvc, String email) throws Exception {
        return login(mvc, email, TestAccounts.PASSWORD)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookies();
    }

    public static ResultActions login(MockMvc mvc, String email, String password) throws Exception {
        return login(mvc, email, password, fromNewAddress());
    }

    public static ResultActions login(MockMvc mvc, String email, String password, RequestPostProcessor address)
            throws Exception {
        String body = """
                {"correo":"%s","contrasena":"%s"}""".formatted(email, password);
        return mvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .with(address)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
