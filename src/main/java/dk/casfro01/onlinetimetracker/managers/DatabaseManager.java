package dk.casfro01.onlinetimetracker.managers;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.model.PlayerData;
import dk.casfro01.onlinetimetracker.util.TimeUtil;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class DatabaseManager {

    private final OnlineTimeTracker plugin;
    private Connection connection;

    public DatabaseManager(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    public synchronized boolean init() {
        try {
            File dataFolder = plugin.getDataFolder();
            if (!dataFolder.exists()) dataFolder.mkdirs();

            Class.forName("org.sqlite.JDBC");
            File dbFile = new File(dataFolder, "data.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());

            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL");
                stmt.execute(
                    "CREATE TABLE IF NOT EXISTS players (" +
                    "uuid TEXT PRIMARY KEY, " +
                    "name TEXT NOT NULL, " +
                    "seconds BIGINT NOT NULL DEFAULT 0)"
                );
            }
            plugin.getLogger().info("Database created.");
            return true;
        } catch (Exception e) {
            plugin.getLogger().severe("Could not init database: " + e.getMessage());
            return false;
        }
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error occurred when closing database: " + e.getMessage());
        }
    }

    private boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public synchronized long getSeconds(UUID uuid) {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT seconds FROM players WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getLong("seconds");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0L;
    }

    /**
     * Adds seconds to the player's current seconds
     */
    public synchronized void addSeconds(UUID uuid, String name, long sessionSeconds) {
        if (sessionSeconds <= 0) return;
        try {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO players (uuid, name, seconds) VALUES (?, ?, 0)")) {
                ps.setString(1, uuid.toString());
                ps.setString(2, name);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE players SET name = ?, seconds = seconds + ? WHERE uuid = ?")) {
                ps.setString(1, name);
                ps.setLong(2, sessionSeconds);
                ps.setString(3, uuid.toString());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Set seconds for a player (absolute)
     */
    public synchronized void setSeconds(UUID uuid, String name, long totalSeconds) {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR REPLACE INTO players (uuid, name, seconds) VALUES (?, ?, ?)")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, name);
            ps.setLong(3, totalSeconds);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public synchronized List<PlayerData> getTopPlayers(int limit) {
        List<PlayerData> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT uuid, name, seconds FROM players ORDER BY seconds DESC LIMIT ?")) {
            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new PlayerData(
                    UUID.fromString(rs.getString("uuid")),
                    rs.getString("name"),
                    rs.getLong("seconds")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public synchronized List<PlayerData> getAllPlayers() {
        List<PlayerData> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT uuid, name, seconds FROM players ORDER BY seconds DESC")) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new PlayerData(
                    UUID.fromString(rs.getString("uuid")),
                    rs.getString("name"),
                    rs.getLong("seconds")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public synchronized void resetAll() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("DELETE FROM players");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Dumps all data (Active sessions and stores (db))
     */
    public File dumpToFile(List<PlayerData> mergedData) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        File dumpFile = new File(plugin.getDataFolder(), "dump_" + timestamp + ".txt");

        List<PlayerData> sorted = new ArrayList<>(mergedData);
        sorted.sort((a, b) -> Long.compare(b.getSeconds(), a.getSeconds()));

        try (PrintWriter writer = new PrintWriter(new FileWriter(dumpFile))) {
            writer.println("=== OnlineTimeTracker Data Dump ===");
            writer.println("Dato: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            writer.println("Amount of players: " + sorted.size());
            writer.println();
            writer.printf("%-5s %-20s %-15s %-36s%n", "Rank", "Name", "Time", "UUID");
            writer.println("-------------------------------------------------------------------------------");
            for (int i = 0; i < sorted.size(); i++) {
                PlayerData pd = sorted.get(i);
                writer.printf("%-5d %-20s %-15s %-36s%n",
                    i + 1,
                    pd.getName(),
                    TimeUtil.formatFull(pd.getSeconds()),
                    pd.getUuid().toString()
                );
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Could not write dump-file: " + e.getMessage());
            return null;
        }
        return dumpFile;
    }
}
