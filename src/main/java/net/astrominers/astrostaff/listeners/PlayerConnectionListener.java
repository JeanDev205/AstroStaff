package net.astrominers.astrostaff.listeners;

import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;

public class PlayerConnectionListener {

    private final AstroStaff plugin;

    public PlayerConnectionListener(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Subscribe(order = PostOrder.LAST)
    public void onLogin(LoginEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getStaffManager().isStaff(player)) return;

        // Cargar información del staff
        plugin.getStaffManager().loadStaff(player);

        // Iniciar sesión si está configurado
        if (plugin.getConfigManager().isAutoStartSessions()) {
            plugin.getServer().getScheduler()
                .buildTask(plugin, () -> {
                    if (player.isActive()) {
                        plugin.getSessionManager().startSession(player);
                    }
                })
                .delay(java.time.Duration.ofSeconds(1))
                .schedule();
        }

        // Notificar conexión en Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getServer().getScheduler()
                .buildTask(plugin, () -> {
                    String server = player.getCurrentServer()
                        .map(s -> s.getServerInfo().getName())
                        .orElse("lobby");
                    plugin.getDiscordBot().sendStaffConnection(player.getUsername(), true, server);
                })
                .delay(java.time.Duration.ofSeconds(2))
                .schedule();
        }

        // Notificar a otros staff
        plugin.getStaffChatManager().broadcastToStaff(
            String.format("&a&l+ &7%s se ha conectado al network", player.getUsername())
        );
    }

    @Subscribe(order = PostOrder.LAST)
    public void onDisconnect(DisconnectEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getStaffManager().isStaff(player)) return;

        // Finalizar sesión
        if (plugin.getSessionManager().hasActiveSession(player.getUniqueId())) {
            plugin.getSessionManager().endSession(player);
        }

        // Notificar desconexión en Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffConnection(player.getUsername(), false, "");
        }

        // Notificar a otros staff
        plugin.getStaffChatManager().broadcastToStaff(
            String.format("&c&l- &7%s se ha desconectado del network", player.getUsername())
        );

        // Limpiar datos
        plugin.getStaffManager().unloadStaff(player.getUniqueId());
        plugin.getStaffChatManager().removePlayer(player.getUniqueId());
    }
}