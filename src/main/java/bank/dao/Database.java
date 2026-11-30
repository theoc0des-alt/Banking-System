package bank.dao;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    // The app uses a file database; the integration test overrides this with an in-memory one
    private static final String DEFAULT_URL = "jdbc:h2:./data/bankdb";

    private Database() { }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(System.getProperty("bank.db.url", DEFAULT_URL), "sa", "");
    }

    // Reads schema.sql and creates the tables if they don't exist yet
    public static void createTables() {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection c = getConnection(); Statement st = c.createStatement()) {
                for (String part : sql.split(";")) {
                    if (!part.isBlank()) {
                        st.execute(part);
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not create tables: " + e.getMessage(), e);
        }
    }
}