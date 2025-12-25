package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Comando para ver estadísticas del staff en tiempo real
 * Uso: /staffstats [jugador]
 */
public class StaffStatsCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffStatsCommand(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player)) {
            invocation.source().sendMessage(Component.text("Este comando solo puede ser ejecutado por jugadores."));
            return;
        }

        Player player = (Player) invocation.source();
        String[] args = invocation.arguments();

        if (!player.hasPermission("astrostaff.stats")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        if (args.length == 0) {
            // Mostrar estadísticas generales
            showGeneralStats(player);
        } else {
            // Mostrar estadísticas de un jugador específico
            String targetName = args[0];
            showPlayerStats(player, targetName);
        }
    }

    private void showGeneralStats(Player player) {
        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lEstadísticas Generales del Staff");
        sendMessage(player, "");

        // Staff online
        int onlineStaff = plugin.getStaffManager().getOnlineStaffCount();
        sendMessage(player, "&7Staff Online: &e" + onlineStaff);

        // Sesiones activas
        int activeSessions = 0;
        for (Player p : plugin.getServer().getAllPlayers()) {
            if (plugin.getSessionManager().hasActiveSession(p.getUniqueId())) {
                activeSessions++;
            }
        }
        sendMessage(player, "&7Sesiones Activas: &a" + activeSessions);

        // Total de staff registrado
        int totalStaff = getTotalStaffCount();
        sendMessage(player, "&7Total Staff Registrado: &b" + totalStaff);

        // Tiempo total esta semana
        long totalTime = getTotalWeeklyTime();
        sendMessage(player, "&7Tiempo Total (Semana): &e" + formatDuration(totalTime));

        // Promedio de tiempo por staff
        if (totalStaff > 0) {
            long avgTime = totalTime / totalStaff;
            sendMessage(player, "&7Promedio por Staff: &e" + formatDuration(avgTime));
        }

        sendMessage(player, "");
        sendMessage(player, "&7Usa &f/staffstats <jugador> &7para ver estadísticas individuales");
        sendMessage(player, "&8&m                                    ");
    }

    private void showPlayerStats(Player player, String targetName) {
        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);
        UUID targetUuid;
        String displayName;

        if (targetOpt.isPresent()) {
            targetUuid = targetOpt.get().getUniqueId();
            displayName = targetOpt.get().getUsername();
        } else {
            // Buscar en la base de datos
            try {
                ResultSet rs = plugin.getDatabaseManager().query(
                    "SELECT uuid FROM astro_staff WHERE username = ? LIMIT 1",
                    targetName
                );
                if (rs != null && rs.next()) {
                    targetUuid = UUID.fromString(rs.getString("uuid"));
                    displayName = targetName;
                } else {
                    sendMessage(player, plugin.getConfigManager().getMessage("player-not-found"));
                    return;
                }
            } catch (Exception e) {
                sendMessage(player, "&cError buscando jugador.");
                return;
            }
        }

        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lEstadísticas de &e" + displayName);
        sendMessage(player, "");

        // Estado actual
        boolean isOnline = targetOpt.isPresent();
        boolean hasSession = isOnline && plugin.getSessionManager().hasActiveSession(targetUuid);
        
        sendMessage(player, "&7Estado: " + (isOnline ? "&aOnline" : "&cOffline"));
        if (hasSession) {
            sendMessage(player, "&7Sesión Actual: &aActiva");
            long sessionTime = plugin.getSessionManager().getCurrentSessionDuration(targetUuid);
            sendMessage(player, "&7Tiempo en Sesión: &e" + plugin.getSessionManager().formatDuration(sessionTime));
        }

        sendMessage(player, "");

        // Estadísticas históricas
        try {
            // Tiempo total
            ResultSet rs = plugin.getDatabaseManager().query(
                "SELECT total_time FROM astro_staff WHERE uuid = ?",
                targetUuid.toString()
            );
            if (rs != null && rs.next()) {
                long totalTime = rs.getLong("total_time");
                sendMessage(player, "&7Tiempo Total: &e" + formatDuration(totalTime));
            }

            // Sesiones esta semana
            long weekAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000);
            rs = plugin.getDatabaseManager().query(
                "SELECT COUNT(*) as count, SUM(COALESCE(duration, 0)) as time " +
                "FROM astro_sessions WHERE uuid = ? AND start_time >= ?",
                targetUuid.toString(), weekAgo
            );
            if (rs != null && rs.next()) {
                int sessionCount = rs.getInt("count");
                long weekTime = rs.getLong("time");
                sendMessage(player, "&7Sesiones (Semana): &b" + sessionCount);
                sendMessage(player, "&7Tiempo (Semana): &e" + formatDuration(weekTime));
            }

            // Última actividad
            rs = plugin.getDatabaseManager().query(
                "SELECT timestamp, action FROM astro_staff_activity " +
                "WHERE uuid = ? ORDER BY timestamp DESC LIMIT 1",
                targetUuid.toString()
            );
            if (rs != null && rs.next()) {
                long timestamp = rs.getLong("timestamp");
                String action = rs.getString("action");
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
                sendMessage(player, "&7Última Actividad: &f" + action);
                sendMessage(player, "&7Fecha: &f" + sdf.format(new Date(timestamp)));
            }

        } catch (Exception e) {
            sendMessage(player, "&cError obteniendo estadísticas.");
            plugin.getLogger().error("Error obteniendo stats", e);
        }

        sendMessage(player, "&8&m                                    ");
    }

    private int getTotalStaffCount() {
        try {
            ResultSet rs = plugin.getDatabaseManager().query(
                "SELECT COUNT(*) as count FROM astro_staff WHERE is_active = true"
            );
            if (rs != null && rs.next()) {
                return rs.getInt("count");
            }
        } catch (Exception e) {
            plugin.getLogger().error("Error contando staff", e);
        }
        return 0;
    }

    private long getTotalWeeklyTime() {
        long weekAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000);
        try {
            ResultSet rs = plugin.getDatabaseManager().query(
                "SELECT SUM(COALESCE(duration, 0)) as total FROM astro_sessions WHERE start_time >= ?",
                weekAgo
            );
            if (rs != null && rs.next()) {
                return rs.getLong("total");
            }
        } catch (Exception e) {
            plugin.getLogger().error("Error obteniendo tiempo semanal", e);
        }
        return 0;
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes % 60);
        } else if (minutes > 0) {
            return String.format("%dm", minutes);
        } else {
            return "0m";
        }
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.stats");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
            message.startsWith("&") ? message : plugin.getConfigManager().getPrefix() + message
        ));
    }
}