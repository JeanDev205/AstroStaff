package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.astrominers.astrostaff.models.StaffMember;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.*;

public class StaffInfoCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffInfoCommand(AstroStaff plugin) {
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

        if (!player.hasPermission("astrostaff.info")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        // Si no hay argumentos, mostrar info propia
        if (args.length == 0) {
            showStaffInfo(player, player);
            return;
        }

        // Buscar al staff mencionado
        Optional<Player> targetOpt = plugin.getServer().getPlayer(args[0]);
        if (targetOpt.isEmpty()) {
            sendMessage(player, plugin.getConfigManager().getMessage("player-not-found"));
            return;
        }

        Player target = targetOpt.get();
        if (!plugin.getStaffManager().isStaff(target)) {
            sendMessage(player, "&cEse jugador no es parte del staff.");
            return;
        }

        showStaffInfo(player, target);
    }

    private void showStaffInfo(Player viewer, Player target) {
        StaffMember member = plugin.getStaffManager().getStaffMember(target.getUniqueId());
        boolean hasSession = plugin.getSessionManager().hasActiveSession(target.getUniqueId());
        
        String server = target.getCurrentServer()
            .map(s -> s.getServerInfo().getName())
            .orElse("unknown");

        sendMessage(viewer, "");
        sendMessage(viewer, "&8&m                                    ");
        sendMessage(viewer, "&6&lInformación de Staff");
        sendMessage(viewer, "");
        sendMessage(viewer, "&7Jugador: &f" + target.getUsername());
        sendMessage(viewer, "&7Rango: &e" + (member != null ? member.getRank() : "Unknown"));
        sendMessage(viewer, "&7Servidor: &b" + server);
        sendMessage(viewer, "&7Estado: " + (hasSession ? "&aEn servicio" : "&cFuera de servicio"));
        
        if (hasSession) {
            long duration = plugin.getSessionManager().getCurrentSessionDuration(target.getUniqueId());
            sendMessage(viewer, "&7Tiempo en línea: &f" + plugin.getSessionManager().formatDuration(duration));
        }

        // Mostrar actividad reciente
        List<Map<String, Object>> recentActivity = plugin.getDatabaseManager()
            .getRecentActivity(target.getUniqueId(), 5);
        
        if (!recentActivity.isEmpty()) {
            sendMessage(viewer, "");
            sendMessage(viewer, "&7Actividad reciente:");
            for (Map<String, Object> activity : recentActivity) {
                String action = (String) activity.get("action");
                long timestamp = (long) activity.get("timestamp");
                long ago = System.currentTimeMillis() - timestamp;
                sendMessage(viewer, "  &8• &f" + action + " &7(" + formatTimeAgo(ago) + ")");
            }
        }

        sendMessage(viewer, "&8&m                                    ");
    }

    private String formatTimeAgo(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) return "hace " + days + "d";
        if (hours > 0) return "hace " + hours + "h";
        if (minutes > 0) return "hace " + minutes + "m";
        return "hace " + seconds + "s";
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.info");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }
}