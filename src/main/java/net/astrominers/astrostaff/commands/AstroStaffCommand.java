package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class AstroStaffCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public AstroStaffCommand(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (invocation.arguments().length == 0) {
            showHelp(invocation.source());
            return;
        }

        String subCommand = invocation.arguments()[0].toLowerCase();

        switch (subCommand) {
            case "reload":
                if (!invocation.source().hasPermission("astrostaff.admin")) {
                    sendMessage(invocation.source(), plugin.getConfigManager().getMessage("no-permission"));
                    return;
                }
                plugin.getConfigManager().loadConfig();
                sendMessage(invocation.source(), plugin.getConfigManager().getMessage("reload-success"));
                break;

            case "info":
                showInfo(invocation.source());
                break;

            case "help":
            default:
                showHelp(invocation.source());
                break;
        }
    }

    private void showHelp(com.velocitypowered.api.command.CommandSource source) {
        sendMessage(source, "");
        sendMessage(source, "&8&m                                    ");
        sendMessage(source, "&6&lAstro&e&lStaff &8- &7Comandos");
        sendMessage(source, "");
        sendMessage(source, "&e/staffchat <mensaje> &7- &fEnviar mensaje al staff chat");
        sendMessage(source, "&e/sc &7- &fActivar/desactivar staff chat automático");
        sendMessage(source, "&e/staffinfo [jugador] &7- &fVer información del staff");
        sendMessage(source, "&e/staffsessions &7- &fVer tus sesiones activas");
        sendMessage(source, "&e/staffreport [weekly] &7- &fVer reportes de staff");
        sendMessage(source, "&e/staffalert <mensaje> &7- &fEnviar alerta urgente");
        sendMessage(source, "&e/staffvanish &7- &fActivar/desactivar modo vanish");
        sendMessage(source, "&e/staffnotes <player> <nota> &7- &fAñadir nota a un staff");
        sendMessage(source, "&e/staffnotes view <player> &7- &fVer notas de un staff");
        sendMessage(source, "");
        sendMessage(source, "&7Admin:");
        sendMessage(source, "&e/astrostaff reload &7- &fRecargar configuración");
        sendMessage(source, "&e/astrostaff info &7- &fInformación del plugin");
        sendMessage(source, "&8&m                                    ");
    }

    private void showInfo(com.velocitypowered.api.command.CommandSource source) {
        int onlineStaff = plugin.getStaffManager().getOnlineStaffCount();
        int activeSessions = 0;
        
        for (Player player : plugin.getServer().getAllPlayers()) {
            if (plugin.getSessionManager().hasActiveSession(player.getUniqueId())) {
                activeSessions++;
            }
        }

        sendMessage(source, "");
        sendMessage(source, "&8&m                                    ");
        sendMessage(source, "&6&lAstro&e&lStaff &8- &7Sistema de Gestión");
        sendMessage(source, "");
        sendMessage(source, "&7Versión: &e1.0.0");
        sendMessage(source, "&7Autor: &ertxjean");
        sendMessage(source, "&7Network: &bAstroMiners");
        sendMessage(source, "");
        sendMessage(source, "&7Staff Online: &e" + onlineStaff);
        sendMessage(source, "&7Sesiones Activas: &a" + activeSessions);
        sendMessage(source, "&7Discord: " + (plugin.getConfigManager().isDiscordEnabled() ? "&aConectado" : "&cDesconectado"));
        sendMessage(source, "");
        sendMessage(source, "&8&m                                    ");
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.command");
    }

    private void sendMessage(com.velocitypowered.api.command.CommandSource source, String message) {
        source.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }
}