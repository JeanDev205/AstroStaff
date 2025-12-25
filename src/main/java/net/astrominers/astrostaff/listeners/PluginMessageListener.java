package net.astrominers.astrostaff.listeners;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import net.astrominers.astrostaff.AstroStaff;

import java.util.Optional;
import java.util.UUID;

/**
 * Listener para Plugin Messaging entre Velocity y servidores backend
 * Permite la comunicación bidireccional para el sistema de StaffChat
 */
public class PluginMessageListener {

    private final AstroStaff plugin;

    public PluginMessageListener(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        // Solo procesar mensajes de nuestro canal
        if (!event.getIdentifier().getId().equals("astrostaff:main")) {
            return;
        }

        // Solo procesar mensajes desde servidores backend
        if (!(event.getSource() instanceof ServerConnection)) {
            return;
        }

        ServerConnection server = (ServerConnection) event.getSource();
        
        try {
            ByteArrayDataInput in = ByteStreams.newDataInput(event.getData());
            String subchannel = in.readUTF();

            if (subchannel.equals("StaffChatMessage")) {
                // Mensaje de staff chat desde un servidor backend
                handleStaffChatMessage(in, server);
            }

        } catch (Exception e) {
            plugin.getLogger().error("Error procesando plugin message", e);
        }
    }

    /**
     * Maneja mensajes de staff chat que vienen desde servidores backend
     */
    private void handleStaffChatMessage(ByteArrayDataInput in, ServerConnection server) {
        try {
            String uuidStr = in.readUTF();
            String username = in.readUTF();
            String message = in.readUTF();

            UUID uuid = UUID.fromString(uuidStr);
            
            // Obtener el jugador
            Optional<Player> playerOpt = plugin.getServer().getPlayer(uuid);
            if (playerOpt.isEmpty()) {
                plugin.getLogger().warn("Jugador no encontrado para mensaje de staff chat: " + username);
                return;
            }

            Player player = playerOpt.get();

            // Verificar permisos
            if (!player.hasPermission("astrostaff.chat")) {
                return;
            }

            // Enviar el mensaje a través del sistema normal de staff chat
            plugin.getStaffChatManager().sendStaffMessage(player, message);

            plugin.getLogger().info("[StaffChat] " + username + ": " + message);

        } catch (Exception e) {
            plugin.getLogger().error("Error procesando mensaje de staff chat", e);
        }
    }
}