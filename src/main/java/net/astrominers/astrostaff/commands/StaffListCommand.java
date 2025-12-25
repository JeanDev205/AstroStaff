package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.astrominers.astrostaff.models.StaffMember;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayList;
import java.util.List;

/**
 * Comando para listar todo el staff online
 * Uso: /stafflist
 */
public class StaffListCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffListCommand(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player)) {
            invocation.source().sendMessage(Component.text("Este comando solo puede ser ejecutado por jugadores."));
            return;
        }

        Player player = (Player) invocation.source();

        if (!player.hasPermission("astrostaff.list")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        List<StaffInfo> staffList = new ArrayList<>();

        // Recopilar información del staff online
        for (Player p : plugin.getServer().getAllPlayers()) {
            if (!plugin.getStaffManager().isStaff(p)) continue;

            StaffMember member = plugin.getStaffManager().getStaffMember(p.getUniqueId());
            String server = p.getCurrentServer()
                .map(s -> s.getServerInfo().getName())
                .orElse("unknown");
            
            boolean hasSession = plugin.getSessionManager().hasActiveSession(p.getUniqueId());
            long sessionTime = hasSession ? plugin.getSessionManager().getCurrentSessionDuration(p.getUniqueId()) : 0;
            boolean vanished = plugin.getStaffManager().isVanished(p.getUniqueId());

            staffList.add(new StaffInfo(
                p.getUsername(),
                member != null ? member.getRank() : "Staff",
                server,
                hasSession,
                sessionTime,
                vanished
            ));
        }

        // Mostrar lista
        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lStaff Online &8(&e" + staffList.size() + "&8)");
        sendMessage(player, "");

        if (staffList.isEmpty()) {
            sendMessage(player, "&7No hay staff conectado actualmente.");
        } else {
            // Agrupar por rango
            List<StaffInfo> managers = new ArrayList<>();
            List<StaffInfo> admins = new ArrayList<>();
            List<StaffInfo> mods = new ArrayList<>();
            List<StaffInfo> helpers = new ArrayList<>();
            List<StaffInfo> others = new ArrayList<>();

            for (StaffInfo info : staffList) {
                switch (info.rank.toLowerCase()) {
                    case "manager":
                        managers.add(info);
                        break;
                    case "admin":
                        admins.add(info);
                        break;
                    case "moderador":
                    case "moderator":
                        mods.add(info);
                        break;
                    case "helper":
                        helpers.add(info);
                        break;
                    default:
                        others.add(info);
                        break;
                }
            }

            // Mostrar por rango
            if (!managers.isEmpty()) {
                sendMessage(player, "&6&lManagers &8(&e" + managers.size() + "&8)");
                for (StaffInfo info : managers) {
                    displayStaff(player, info);
                }
                sendMessage(player, "");
            }

            if (!admins.isEmpty()) {
                sendMessage(player, "&c&lAdmins &8(&e" + admins.size() + "&8)");
                for (StaffInfo info : admins) {
                    displayStaff(player, info);
                }
                sendMessage(player, "");
            }

            if (!mods.isEmpty()) {
                sendMessage(player, "&9&lModeradores &8(&e" + mods.size() + "&8)");
                for (StaffInfo info : mods) {
                    displayStaff(player, info);
                }
                sendMessage(player, "");
            }

            if (!helpers.isEmpty()) {
                sendMessage(player, "&a&lHelpers &8(&e" + helpers.size() + "&8)");
                for (StaffInfo info : helpers) {
                    displayStaff(player, info);
                }
                sendMessage(player, "");
            }

            if (!others.isEmpty()) {
                sendMessage(player, "&7&lOtros &8(&e" + others.size() + "&8)");
                for (StaffInfo info : others) {
                    displayStaff(player, info);
                }
            }
        }

        sendMessage(player, "&8&m                                    ");

        // Enviar a Discord si está habilitado
        if (player.hasPermission("astrostaff.list.discord") && 
            plugin.getConfigManager().isDiscordEnabled() && 
            plugin.getDiscordBot() != null) {
            
            sendStaffListToDiscord(staffList);
        }
    }

    private void displayStaff(Player player, StaffInfo info) {
        String status = info.hasSession ? "&a●" : "&c●";
        String vanish = info.vanished ? "&7[V]" : "";
        String sessionTime = info.hasSession ? " &8(&e" + formatTime(info.sessionTime) + "&8)" : "";
        
        sendMessage(player, "  " + status + " &7" + info.username + vanish + " &8- &b" + info.server + sessionTime);
    }

    private void sendStaffListToDiscord(List<StaffInfo> staffList) {
        if (plugin.getDiscordBot() == null) return;

        StringBuilder content = new StringBuilder();
        content.append("**Staff Online:** ").append(staffList.size()).append("\n\n");

        for (StaffInfo info : staffList) {
            String status = info.hasSession ? "🟢" : "🔴";
            String vanish = info.vanished ? " 👻" : "";
            content.append(status).append(" **").append(info.username).append("**")
                .append(vanish)
                .append(" - ").append(info.server);
            
            if (info.hasSession) {
                content.append(" (").append(formatTime(info.sessionTime)).append(")");
            }
            content.append("\n");
        }

        // Aquí podrías enviar a un canal específico de Discord
        plugin.getStaffManager().logActivity(
            null,
            "STAFF_LIST",
            "Lista de staff generada: " + staffList.size() + " online"
        );
    }

    private String formatTime(long millis) {
        long minutes = millis / (1000 * 60);
        long hours = minutes / 60;
        minutes = minutes % 60;

        if (hours > 0) {
            return hours + "h " + minutes + "m";
        } else {
            return minutes + "m";
        }
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.list");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }

    // Clase auxiliar para almacenar información del staff
    private static class StaffInfo {
        String username;
        String rank;
        String server;
        boolean hasSession;
        long sessionTime;
        boolean vanished;

        StaffInfo(String username, String rank, String server, boolean hasSession, long sessionTime, boolean vanished) {
            this.username = username;
            this.rank = rank;
            this.server = server;
            this.hasSession = hasSession;
            this.sessionTime = sessionTime;
            this.vanished = vanished;
        }
    }
}