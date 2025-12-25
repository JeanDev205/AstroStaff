package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.List;
import java.util.Map;

public class StaffReportCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffReportCommand(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player)) {
            invocation.source().sendMessage(Component.text("Este comando solo puede ser ejecutado por jugadores."));
            return;
        }

        Player player = (Player) invocation.source();

        if (!player.hasPermission("astrostaff.report")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        String[] args = invocation.arguments();

        if (args.length > 0 && args[0].equalsIgnoreCase("weekly")) {
            generateWeeklyReport(player);
        } else {
            showQuickStats(player);
        }
    }

    private void showQuickStats(Player player) {
        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lEstadísticas Rápidas de Staff");
        sendMessage(player, "");

        int onlineStaff = plugin.getStaffManager().getOnlineStaffCount();
        sendMessage(player, "&7Staff Online: &e" + onlineStaff);

        int activeSessions = 0;
        for (Player p : plugin.getServer().getAllPlayers()) {
            if (plugin.getSessionManager().hasActiveSession(p.getUniqueId())) {
                activeSessions++;
            }
        }
        sendMessage(player, "&7Sesiones Activas: &a" + activeSessions);

        sendMessage(player, "");
        sendMessage(player, "&7Usa &f/sreport weekly &7para ver el reporte semanal");
        sendMessage(player, "&8&m                                    ");
    }

    private void generateWeeklyReport(Player player) {
        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lReporte Semanal de Staff");
        sendMessage(player, "");

        int limit = plugin.getConfigManager().getTopWeeklyDisplay();
        List<Map<String, Object>> topStaff = plugin.getDatabaseManager().getTopStaffWeekly(limit);

        if (topStaff.isEmpty()) {
            sendMessage(player, "&cNo hay datos suficientes para generar el reporte.");
            sendMessage(player, "&8&m                                    ");
            return;
        }

        sendMessage(player, "&7Top " + limit + " Staff por tiempo de actividad:");
        sendMessage(player, "");

        int position = 1;
        for (Map<String, Object> staff : topStaff) {
            String username = (String) staff.get("username");
            long totalTime = (long) staff.get("total_time");

            String positionColor = position == 1 ? "&6" : position == 2 ? "&7" : position == 3 ? "&c" : "&f";
            String medal = position == 1 ? "🥇" : position == 2 ? "🥈" : position == 3 ? "🥉" : "▪";

            double hours = totalTime / (1000.0 * 60 * 60);
            
            if (hours >= plugin.getConfigManager().getMinimumTimeHours()) {
                sendMessage(player, String.format("  %s %s#%d &8- &f%s &8- &e%.1fh",
                    medal, positionColor, position, username, hours));
            }

            position++;
        }

        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");

        // Enviar reporte a Discord si está habilitado
        if (player.hasPermission("astrostaff.report.discord") && 
            plugin.getConfigManager().isDiscordEnabled() && 
            plugin.getDiscordBot() != null) {
            
            plugin.getDiscordBot().sendWeeklyReport(topStaff);
            sendMessage(player, "&aReporte enviado a Discord exitosamente.");
        }
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.report");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }
}