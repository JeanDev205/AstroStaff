package net.astrominers.astrostaff.managers;

import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.astrominers.astrostaff.models.StaffSession;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {

    private final AstroStaff plugin;
    private final Map<UUID, StaffSession> activeSessions;

    public SessionManager(AstroStaff plugin) {
        this.plugin = plugin;
        this.activeSessions = new ConcurrentHashMap<>();
    }

    public void startSession(Player player) {
        if (!plugin.getStaffManager().isStaff(player)) return;

        String server = player.getCurrentServer()
            .map(s -> s.getServerInfo().getName())
            .orElse("unknown");
        
        String ip = player.getRemoteAddress().getAddress().getHostAddress();

        StaffSession session = new StaffSession(
            player.getUniqueId(),
            player.getUsername(),
            System.currentTimeMillis(),
            server
        );

        activeSessions.put(player.getUniqueId(), session);
        
        plugin.getDatabaseManager().startSession(
            player.getUniqueId(),
            player.getUsername(),
            server,
            ip
        );

        plugin.getStaffManager().logActivity(
            player,
            "SESSION_START",
            "Sesión iniciada en " + server
        );
    }

    public void endSession(Player player) {
        UUID uuid = player.getUniqueId();
        StaffSession session = activeSessions.remove(uuid);

        if (session == null) return;

        String server = player.getCurrentServer()
            .map(s -> s.getServerInfo().getName())
            .orElse("unknown");

        plugin.getDatabaseManager().endSession(uuid, server);

        long duration = System.currentTimeMillis() - session.getStartTime();
        
        plugin.getStaffManager().logActivity(
            player,
            "SESSION_END",
            String.format("Sesión finalizada. Duración: %s", formatDuration(duration))
        );
    }

    public boolean hasActiveSession(UUID uuid) {
        return activeSessions.containsKey(uuid);
    }

    public StaffSession getActiveSession(UUID uuid) {
        return activeSessions.get(uuid);
    }

    public long getCurrentSessionDuration(UUID uuid) {
        StaffSession session = activeSessions.get(uuid);
        if (session == null) return 0;
        return System.currentTimeMillis() - session.getStartTime();
    }

    public String formatDuration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes % 60, seconds % 60);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, seconds % 60);
        } else {
            return String.format("%ds", seconds);
        }
    }
}