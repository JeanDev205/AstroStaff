package net.astrominers.astrostaff.listeners;

import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;

public class ServerSwitchListener {

    private final AstroStaff plugin;

    public ServerSwitchListener(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Subscribe(order = PostOrder.LAST)
    public void onServerSwitch(ServerConnectedEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getStaffManager().isStaff(player)) return;

        String serverName = event.getServer().getServerInfo().getName();

        // Log de actividad
        plugin.getStaffManager().logActivity(
            player,
            "SERVER_SWITCH",
            "Cambió al servidor: " + serverName
        );

        // Notificar en Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffActivity(
                player.getUsername(),
                "Cambio de servidor",
                "Ahora está en: " + serverName
            );
        }
    }
}