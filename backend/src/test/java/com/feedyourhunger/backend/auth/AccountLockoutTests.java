package com.feedyourhunger.backend.auth;

import static com.feedyourhunger.backend.support.TestSessions.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.feedyourhunger.backend.support.TestAccounts;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AccountLockoutTests {

    private static final String BAD_CREDENTIALS = "Correo o contraseña incorrectos";
    private static final String WRONG_PASSWORD = "otra-clave-distinta";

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
    void fourFailures_doNotLockTheAccount_andASuccessfulLoginResetsTheCounters() throws Exception {
        String email = accounts.createClient();

        failLogin(email, 4);

        assertThat(failedAttempts(email)).isEqualTo(4);
        assertThat(lockedUntil(email)).isNull();

        login(mvc, email, TestAccounts.PASSWORD).andExpect(status().isOk());

        assertThat(failedAttempts(email)).isZero();
        assertThat(lockedUntil(email)).isNull();
    }

    @Test
    void fiveFailures_lockTheAccount_evenForTheCorrectPassword() throws Exception {
        String email = accounts.createClient();

        failLogin(email, 5);

        assertThat(failedAttempts(email)).isEqualTo(5);
        OffsetDateTime lockedUntil = lockedUntil(email);
        assertThat(lockedUntil).isNotNull().isAfter(OffsetDateTime.now());

        login(mvc, email, TestAccounts.PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(BAD_CREDENTIALS));

        assertThat(failedAttempts(email)).isEqualTo(5);
        assertThat(lockedUntil(email)).isEqualTo(lockedUntil);
    }

    @Test
    void afterTheLockExpires_theCorrectPasswordLogsInAndResetsTheCounters() throws Exception {
        String email = accounts.createClient();
        failLogin(email, 5);
        jdbc.update("UPDATE usuario SET tiempo_bloqueo = now() - interval '1 minute' WHERE correo = ?", email);

        login(mvc, email, TestAccounts.PASSWORD).andExpect(status().isOk());

        assertThat(failedAttempts(email)).isZero();
        assertThat(lockedUntil(email)).isNull();
    }

    private void failLogin(String email, int times) throws Exception {
        for (int i = 0; i < times; i++) {
            login(mvc, email, WRONG_PASSWORD)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value(BAD_CREDENTIALS));
        }
    }

    private int failedAttempts(String email) {
        return jdbc.queryForObject("SELECT intentos_fallidos FROM usuario WHERE correo = ?", Integer.class, email);
    }

    private OffsetDateTime lockedUntil(String email) {
        return jdbc.queryForObject("SELECT tiempo_bloqueo FROM usuario WHERE correo = ?", OffsetDateTime.class, email);
    }
}
