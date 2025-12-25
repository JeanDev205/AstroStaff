package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class StaffVanishCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffVanishCommand(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player)) {
            invocation.source().sendMessage(Component.text("Este comando solo puede ser ejecutado por jugadores."));
            return;
        }

        Player player = (Player) invocation.source();

        if (!player.hasPermission("astrostaff.vanish")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        plugin.getStaffManager().toggleVanish(player.getUniqueId());
        boolean vanished = plugin.getStaffManager().isVanished(player.getUniqueId());

        if (vanished) {
            sendMessage(player, "&7Ahora estás &ainvisible&7. Los jugadores no pueden verte.");
            plugin.getStaffChatManager().broadcastToStaff(
                String.format("&8[&eV&8] &7%s está en modo vanish", player.getUsername())
            );
            
            plugin.getStaffManager().logActivity(
                player,
                "VANISH_ENABLED",
                "Activó el modo vanish"
            );
        } else {
            sendMessage(player, "&7Ahora estás &cvisible&7. Los jugadores pueden verte.");
            plugin.getStaffChatManager().broadcastToStaff(
                String.format("&8[&eV&8] &7%s salió del modo vanish", player.getUsername())
            );
            
            plugin.getStaffManager().logActivity(
                player,
                "VANISH_DISABLED",
                "Desactivó el modo vanish"
            );
        }

        // Log en Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffActivity(
                player.getUsername(),
                vanished ? "Modo Vanish Activado" : "Modo Vanish Desactivado",
                "El staff " + (vanished ? "ahora es invisible" : "ahora es visible")
            );
        }
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.vanish");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
            plugin.getConfigManager().getPrefix() + message
        ));
    }
}