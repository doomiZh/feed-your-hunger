package com.feedyourhunger.backend.support;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

public class TestAccounts {

    public static final String PASSWORD = "ClaveDePrueba-2026";

    private final JdbcTemplate jdbc;
    private final String passwordHash;

    public TestAccounts(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.passwordHash = encoder.encode(PASSWORD);
    }

    public String createClient() {
        String email = newEmail("cliente");
        long id = insertUser(email, "CLIENTE");
        jdbc.update("INSERT INTO cliente (id, nombre, fecha_consentimiento) VALUES (?, ?, now())",
                id, "Cliente de prueba");
        return email;
    }

    public String createShop(String status) {
        String email = newEmail("comercio");
        long id = insertUser(email, "COMERCIO");
        jdbc.update("""
                INSERT INTO comercio (id, nombre_comercio, direccion, ubicacion, estado)
                VALUES (?, ?, ?, ST_SetSRID(ST_MakePoint(-0.8773, 41.6561), 4326)::geography, ?)""",
                id, "Comercio de prueba", "Calle de prueba 1", status);
        return email;
    }

    public String createAdministrator() {
        String email = newEmail("administrador");
        long id = insertUser(email, "ADMINISTRADOR");
        jdbc.update("INSERT INTO administrador (id) VALUES (?)", id);
        return email;
    }

    private long insertUser(String email, String role) {
        return jdbc.queryForObject(
                "INSERT INTO usuario (correo, contrasena_hash, rol) VALUES (?, ?, ?) RETURNING id",
                Long.class, email, passwordHash, role);
    }

    private String newEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@prueba.test";
    }
}
