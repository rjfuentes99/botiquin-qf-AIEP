package org.example.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Crea conexiones JDBC a la base PostgreSQL local (docker-compose).
 * <p>
 * Los datos se leen de variables de entorno; si no existen se usan los
 * mismos valores por defecto que docker-compose.yml y .env.example.
 */
public final class Conexion {

    private static final String HOST = env("DB_HOST", "localhost");
    private static final String PORT = env("DB_PORT", "5432");
    private static final String NAME = env("DB_NAME", "botiquin");
    private static final String USER = env("DB_USER", "botiquin");
    private static final String PASSWORD = env("DB_PASSWORD", "botiquin");

    private static final String URL = "jdbc:postgresql://" + HOST + ":" + PORT + "/" + NAME;

    private Conexion() {
    }

    /**
     * Abre una conexión nueva. Quien la pida debe cerrarla
     * (idealmente con try-with-resources).
     */
    public static Connection obtener() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String env(String nombre, String porDefecto) {
        String valor = System.getenv(nombre);
        return (valor == null || valor.isBlank()) ? porDefecto : valor;
    }
}
