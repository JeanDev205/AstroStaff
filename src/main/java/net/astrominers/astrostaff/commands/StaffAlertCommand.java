package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class StaffAlertCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffAlertCommand(AstroStaff plugin) {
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

        if (!player.hasPermission("astrostaff.alert")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        if (args.length == 0) {
            sendMessage(player, "&cUso: /staffalert <mensaje>");
            return;
        }

        String message = String.join(" ", args);

        // Enviar alerta a todo el staff
        String alertFormat = "&8[&c&l!&8] &c&lALERTA &8» &f" + message;
        
        for (Player staff : plugin.getServer().getAllPlayers()) {
            if (staff.hasPermission("astrostaff.staff")) {
                staff.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(alertFormat));
            }
        }

        // Enviar a Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffAlert(message, player.getUsername());
        }

        // Log de actividad
        plugin.getStaffManager().logActivity(
            player,
            "STAFF_ALERT",
            message
        );

        sendMessage(player, "&aAlerta enviada a todo el staff.");
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.alert");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
            plugin.getConfigManager().getPrefix() + message
        ));
    }
}