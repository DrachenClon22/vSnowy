package vsnowy.packet;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class WeatherPacketHandler {
    private final Connection connection;

    public WeatherPacketHandler(Path dataDirectory) throws SQLException {
        try {
            java.nio.file.Files.createDirectories(dataDirectory);
            Class.forName("org.sqlite.JDBC");
        } catch (Exception e) {
            throw new RuntimeException("Cannot create plugin directory", e);
        }

        Path databasePath = dataDirectory.resolve("database.db");

        this.connection = DriverManager.getConnection(
                "jdbc:sqlite:" + databasePath);

        createTables();
    }

    private void createTables() throws SQLException {
        String sql = """
                CREATE TABLE IF NOT EXISTS players (
                    uuid TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    snow_enabled BOOLEAN DEFAULT FALSE
                );
                """;

        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    public synchronized boolean getSnow(String uuid) throws SQLException {

        String sql = "SELECT snow_enabled FROM players WHERE uuid = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getBoolean("snow_enabled");
                }
            }
        }

        return false;
    }

    public synchronized void setSnow(String uuid, String name, boolean enabled)
            throws SQLException {

        String sql = """
                INSERT INTO players (uuid, name, snow_enabled)
                VALUES (?, ?, ?)
                ON CONFLICT(uuid) DO UPDATE SET
                    snow_enabled = excluded.snow_enabled
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid);
            statement.setString(2, name);
            statement.setBoolean(3, enabled);
            statement.executeUpdate();
        }
    }

    public synchronized void close() throws SQLException {
        if (!connection.isClosed()) {
            connection.close();
        }
    }
}