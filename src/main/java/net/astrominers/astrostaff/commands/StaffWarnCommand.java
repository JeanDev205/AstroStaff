package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Optional;

/**
 * Comando para advertir a miembros del staff
 * Uso: /staffwarn <jugador> <razón>
 */
public class StaffWarnCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffWarnCommand(AstroStaff plugin) {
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

        if (!player.hasPermission("astrostaff.warn")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        if (args.length < 2) {
            sendMessage(player, "&cUso: /staffwarn <jugador> <razón>");
            return;
        }

        String targetName = args[0];
        String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));

        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);
        
        if (targetOpt.isEmpty()) {
            sendMessage(player, plugin.getConfigManager().getMessage("player-not-found"));
            return;
        }

        Player target = targetOpt.get();

        if (!plugin.getStaffManager().isStaff(target)) {
            sendMessage(player, "&cEse jugador no es parte del staff.");
            return;
        }

        // Registrar advertencia en la base de datos
        plugin.getDatabaseManager().execute(
            "INSERT INTO astro_staff_warnings (staff_uuid, warned_by, warned_by_name, reason, timestamp) " +
            "VALUES (?, ?, ?, ?, ?)",
            target.getUniqueId().toString(),
            player.getUniqueId().toString(),
            player.getUsername(),
            reason,
            System.currentTimeMillis()
        );

        // Contar advertencias totales
        int totalWarnings = getWarningCount(target.getUniqueId().toString());

        // Notificar al staff advertido
        sendMessage(target, "");
        sendMessage(target, "&8&m                                    ");
        sendMessage(target, "&c&lADVERTENCIA");
        sendMessage(target, "");
        sendMessage(target, "&7Has recibido una advertencia de &e" + player.getUsername());
        sendMessage(target, "&7Razón: &f" + reason);
        sendMessage(target, "&7Total de advertencias: &c" + totalWarnings);
        sendMessage(target, "&8&m                                    ");

        // Notificar al que advierte
        sendMessage(player, "&aAdvertencia enviada a &e" + targetName);
        sendMessage(player, "&7Total de advertencias: &c" + totalWarnings);

        // Notificar en Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffActivity(
                player.getUsername(),
                "Advertencia de Staff",
                String.format("Staff: %s | Razón: %s | Total: %d", targetName, reason, totalWarnings)
            );
        }

        // Log de actividad
        plugin.getStaffManager().logActivity(
            player,
            "STAFF_WARN",
            String.format("Advirtió a %s. Razón: %s", targetName, reason)
        );
    }

    private int getWarningCount(String uuid) {
        try {
            var rs = plugin.getDatabaseManager().query(
                "SELECT COUNT(*) as count FROM astro_staff_warnings WHERE staff_uuid = ?",
                uuid
            );
            if (rs != null && rs.next()) {
                return rs.getInt("count");
            }
        } catch (Exception e) {
            plugin.getLogger().error("Error contando advertencias", e);
        }
        return 0;
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.warn");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
            message.startsWith("&") ? message : plugin.getConfigManager().getPrefix() + message
        ));
    }
}