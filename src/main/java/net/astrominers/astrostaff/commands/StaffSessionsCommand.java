package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.astrominers.astrostaff.models.StaffSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class StaffSessionsCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffSessionsCommand(AstroStaff plugin) {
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

        if (!player.hasPermission("astrostaff.sessions")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        // Verificar si tiene sesión activa
        boolean hasSession = plugin.getSessionManager().hasActiveSession(player.getUniqueId());
        
        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lGestión de Sesiones");
        sendMessage(player, "");

        if (hasSession) {
            StaffSession session = plugin.getSessionManager().getActiveSession(player.getUniqueId());
            long duration = plugin.getSessionManager().getCurrentSessionDuration(player.getUniqueId());
            
            sendMessage(player, "&7Estado: &aEn servicio");
            sendMessage(player, "&7Tiempo actual: &e" + plugin.getSessionManager().formatDuration(duration));
            sendMessage(player, "&7Servidor: &b" + session.getServerJoined());
            sendMessage(player, "");
            
            if (args.length > 0 && args[0].equalsIgnoreCase("end")) {
                plugin.getSessionManager().endSession(player);
                sendMessage(player, "&cSesión finalizada manualmente.");
                sendMessage(player, "&7Duración total: &e" + plugin.getSessionManager().formatDuration(duration));
            } else {
                sendMessage(player, "&7Usa &f/sessions end &7para finalizar tu sesión");
            }
        } else {
            sendMessage(player, "&7Estado: &cFuera de servicio");
            sendMessage(player, "");
            
            if (args.length > 0 && args[0].equalsIgnoreCase("start")) {
                plugin.getSessionManager().startSession(player);
                sendMessage(player, "&aSesión iniciada exitosamente.");
            } else {
                sendMessage(player, "&7Usa &f/sessions start &7para iniciar una sesión");
            }
        }

        sendMessage(player, "&8&m                                    ");
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.sessions");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }
}