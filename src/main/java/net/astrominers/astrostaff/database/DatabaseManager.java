package net.astrominers.astrostaff.database;

import net.astrominers.astrostaff.AstroStaff;
import net.astrominers.astrostaff.config.ConfigManager;

import java.sql.*;
import java.util.*;

public class DatabaseManager {

    private final AstroStaff plugin;
    private Connection connection;

    public DatabaseManager(AstroStaff plugin) {
        this.plugin = plugin;
    }

    public boolean connect() {
        ConfigManager config = plugin.getConfigManager();
        
        try {
            // --- CARGA MANUAL DEL DRIVER (Vital para Velocity) ---
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                // Si falla el moderno, intentamos con el antiguo
                Class.forName("com.mysql.jdbc.Driver");
            }
            // -----------------------------------------------------

            String url = String.format("jdbc:mysql://%s:%d/%s%s",
                config.getDatabaseHost(),
                config.getDatabasePort(),
                config.getDatabaseName(),
                config.getDatabaseProperties()
            );

            connection = DriverManager.getConnection(url, 
                config.getDatabaseUsername(), 
                config.getDatabasePassword());

            createTables();
            plugin.getLogger().info("Conectado a la base de datos MySQL");
            return true;
            
        } catch (SQLException e) {
            plugin.getLogger().error("Error conectando a la base de datos (SQL Error)", e);
            return false;
        } catch (ClassNotFoundException e) {
            plugin.getLogger().error("Error crítico: No se encontró el Driver de MySQL. Verifica tu pom.xml", e);
            return false;
        }
    }

    private void createTables() {
        // NOTA: He cambiado todos los VARCHAR(16) a VARCHAR(64) para soportar nombres de Discord

        // Tabla de staff
        execute("CREATE TABLE IF NOT EXISTS astro_staff (" +
            "uuid VARCHAR(36) PRIMARY KEY," +
            "username VARCHAR(64) NOT NULL," + // Aumentado a 64
            "rank VARCHAR(32)," +
            "first_join BIGINT," +
            "last_seen BIGINT," +
            "total_time BIGINT DEFAULT 0," +
            "is_active BOOLEAN DEFAULT true," +
            "discord_id VARCHAR(32)" +
            ")");

        // Tabla de sesiones
        execute("CREATE TABLE IF NOT EXISTS astro_sessions (" +
            "id INT AUTO_INCREMENT PRIMARY KEY," +
            "uuid VARCHAR(36) NOT NULL," +
            "username VARCHAR(64) NOT NULL," + // Aumentado a 64
            "start_time BIGINT NOT NULL," +
            "end_time BIGINT," +
            "duration BIGINT," +
            "server_joined VARCHAR(32)," +
            "server_left VARCHAR(32)," +
            "ip_address VARCHAR(45)," +
            "INDEX idx_uuid (uuid)," +
            "INDEX idx_start_time (start_time)" +
            ")");

        // Tabla de actividad del staff
        execute("CREATE TABLE IF NOT EXISTS astro_staff_activity (" +
            "id INT AUTO_INCREMENT PRIMARY KEY," +
            "uuid VARCHAR(36) NOT NULL," +
            "username VARCHAR(64) NOT NULL," + // Aumentado a 64
            "action VARCHAR(64) NOT NULL," +
            "details TEXT," +
            "server VARCHAR(32)," +
            "timestamp BIGINT NOT NULL," +
            "INDEX idx_uuid (uuid)," +
            "INDEX idx_timestamp (timestamp)" +
            ")");

        // Tabla de notas del staff
        execute("CREATE TABLE IF NOT EXISTS astro_staff_notes (" +
            "id INT AUTO_INCREMENT PRIMARY KEY," +
            "staff_uuid VARCHAR(36) NOT NULL," +
            "note TEXT NOT NULL," +
            "added_by VARCHAR(36) NOT NULL," +
            "added_by_name VARCHAR(64)," + // Aumentado a 64
            "timestamp BIGINT NOT NULL," +
            "INDEX idx_staff_uuid (staff_uuid)" +
            ")");

        // Tabla de chat del staff
        execute("CREATE TABLE IF NOT EXISTS astro_staff_chat (" +
            "id INT AUTO_INCREMENT PRIMARY KEY," +
            "uuid VARCHAR(36) NOT NULL," +
            "username VARCHAR(64) NOT NULL," + // Aumentado a 64 (Esto arregla tu error actual)
            "message TEXT NOT NULL," +
            "server VARCHAR(32)," +
            "timestamp BIGINT NOT NULL," +
            "INDEX idx_timestamp (timestamp)" +
            ")");

        // Tabla de reportes semanales
        execute("CREATE TABLE IF NOT EXISTS astro_weekly_reports (" +
            "id INT AUTO_INCREMENT PRIMARY KEY," +
            "week_start BIGINT NOT NULL," +
            "week_end BIGINT NOT NULL," +
            "report_data LONGTEXT," +
            "generated_at BIGINT NOT NULL," +
            "INDEX idx_week (week_start)" +
            ")");
    }

    public void execute(String sql, Object... params) {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.execute();
        } catch (SQLException e) {
            plugin.getLogger().error("Error ejecutando SQL: " + sql, e);
        }
    }

    public ResultSet query(String sql, Object... params) {
        try {
            PreparedStatement stmt = connection.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            return stmt.executeQuery();
        } catch (SQLException e) {
            plugin.getLogger().error("Error ejecutando query: " + sql, e);
            return null;
        }
    }

    // Staff methods
    public void saveStaff(UUID uuid, String username, String rank) {
        execute("INSERT INTO astro_staff (uuid, username, rank, first_join, last_seen) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE username = ?, rank = ?, last_seen = ?",
            uuid.toString(), username, rank, System.currentTimeMillis(), System.currentTimeMillis(),
            username, rank, System.currentTimeMillis());
    }

    public void updateStaffTotalTime(UUID uuid, long additionalTime) {
        execute("UPDATE astro_staff SET total_time = total_time + ?, last_seen = ? WHERE uuid = ?",
            additionalTime, System.currentTimeMillis(), uuid.toString());
    }

    // Session methods
    public void startSession(UUID uuid, String username, String server, String ip) {
        execute("INSERT INTO astro_sessions (uuid, username, start_time, server_joined, ip_address) " +
                "VALUES (?, ?, ?, ?, ?)",
            uuid.toString(), username, System.currentTimeMillis(), server, ip);
    }

    public void endSession(UUID uuid, String server) {
        long endTime = System.currentTimeMillis();
        
        ResultSet rs = query("SELECT start_time FROM astro_sessions " +
            "WHERE uuid = ? AND end_time IS NULL ORDER BY start_time DESC LIMIT 1",
            uuid.toString());
        
        try {
            if (rs != null && rs.next()) {
                long startTime = rs.getLong("start_time");
                long duration = endTime - startTime;
                
                execute("UPDATE astro_sessions SET end_time = ?, duration = ?, server_left = ? " +
                        "WHERE uuid = ? AND end_time IS NULL",
                    endTime, duration, server, uuid.toString());
                
                updateStaffTotalTime(uuid, duration);
            }
        } catch (SQLException e) {
            plugin.getLogger().error("Error cerrando sesión", e);
        }
    }

    public List<Map<String, Object>> getTopStaffWeekly(int limit) {
        long weekAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000);
        List<Map<String, Object>> result = new ArrayList<>();
        
        ResultSet rs = query(
            "SELECT ses.username, SUM(COALESCE(ses.duration, 0)) as total_time " +
            "FROM astro_sessions ses " +
            "WHERE ses.start_time >= ? " +
            "GROUP BY ses.uuid, ses.username " +
            "HAVING total_time > 0 " +
            "ORDER BY total_time DESC LIMIT ?",
            weekAgo, limit);
        
        try {
            while (rs != null && rs.next()) {
                Map<String, Object> data = new HashMap<>();
                data.put("username", rs.getString("username"));
                data.put("total_time", rs.getLong("total_time"));
                result.add(data);
            }
        } catch (SQLException e) {
            plugin.getLogger().error("Error obteniendo top staff semanal", e);
        }
        
        return result;
    }

    // Activity methods
    public void logActivity(UUID uuid, String username, String action, String details, String server) {
        execute("INSERT INTO astro_staff_activity (uuid, username, action, details, server, timestamp) " +
                "VALUES (?, ?, ?, ?, ?, ?)",
            uuid.toString(), username, action, details, server, System.currentTimeMillis());
    }

    public List<Map<String, Object>> getRecentActivity(UUID uuid, int limit) {
        List<Map<String, Object>> result = new ArrayList<>();
        
        ResultSet rs = query(
            "SELECT action, details, server, timestamp FROM astro_staff_activity " +
            "WHERE uuid = ? ORDER BY timestamp DESC LIMIT ?",
            uuid.toString(), limit);
        
        try {
            while (rs != null && rs.next()) {
                Map<String, Object> data = new HashMap<>();
                data.put("action", rs.getString("action"));
                data.put("details", rs.getString("details"));
                data.put("server", rs.getString("server"));
                data.put("timestamp", rs.getLong("timestamp"));
                result.add(data);
            }
        } catch (SQLException e) {
            plugin.getLogger().error("Error obteniendo actividad reciente", e);
        }
        
        return result;
    }

    // Notes methods
    public void addNote(UUID staffUuid, String note, UUID addedBy, String addedByName) {
        execute("INSERT INTO astro_staff_notes (staff_uuid, note, added_by, added_by_name, timestamp) " +
                "VALUES (?, ?, ?, ?, ?)",
            staffUuid.toString(), note, addedBy.toString(), addedByName, System.currentTimeMillis());
    }

    public List<Map<String, Object>> getNotes(UUID staffUuid) {
        List<Map<String, Object>> result = new ArrayList<>();
        
        ResultSet rs = query(
            "SELECT note, added_by_name, timestamp FROM astro_staff_notes " +
            "WHERE staff_uuid = ? ORDER BY timestamp DESC",
            staffUuid.toString());
        
        try {
            while (rs != null && rs.next()) {
                Map<String, Object> data = new HashMap<>();
                data.put("note", rs.getString("note"));
                data.put("added_by", rs.getString("added_by_name"));
                data.put("timestamp", rs.getLong("timestamp"));
                result.add(data);
            }
        } catch (SQLException e) {
            plugin.getLogger().error("Error obteniendo notas", e);
        }
        
        return result;
    }

    // Staff chat methods
    public void logStaffChat(UUID uuid, String username, String message, String server) {
        execute("INSERT INTO astro_staff_chat (uuid, username, message, server, timestamp) " +
                "VALUES (?, ?, ?, ?, ?)",
            uuid.toString(), username, message, server, System.currentTimeMillis());
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().error("Error cerrando conexión", e);
        }
    }
}