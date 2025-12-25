package net.astrominers.astrostaff.managers;

import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StaffChatManager {

    private final AstroStaff plugin;
    private final Set<UUID> staffChatEnabled;
    private final Pattern mentionPattern = Pattern.compile("@(\\w+)");

    public StaffChatManager(AstroStaff plugin) {
        this.plugin = plugin;
        this.staffChatEnabled = ConcurrentHashMap.newKeySet();
    }

    public void toggleStaffChat(UUID uuid) {
        if (staffChatEnabled.contains(uuid)) {
            staffChatEnabled.remove(uuid);
        } else {
            staffChatEnabled.add(uuid);
        }
    }

    public boolean isInStaffChat(UUID uuid) {
        return staffChatEnabled.contains(uuid);
    }

    public void sendStaffMessage(Player sender, String message) {
        String server = sender.getCurrentServer()
            .map(s -> s.getServerInfo().getName())
            .orElse("unknown");

        // Obtener el rango del jugador (si existe)
        String rank = getRankFromPlayer(sender);

        // Procesar menciones para Discord
        String processedMessage = processMentions(message);

        // Formato personalizable desde config.yml
        String format = plugin.getConfigManager().getStaffChatFormat()
            .replace("{player}", sender.getUsername())
            .replace("{message}", message)
            .replace("{server}", server)
            .replace("{rank}", rank);

        Component formattedMessage = LegacyComponentSerializer.legacyAmpersand().deserialize(format);

        // Enviar a todos los staff online
        for (Player player : plugin.getServer().getAllPlayers()) {
            if (player.hasPermission("astrostaff.chat")) {
                player.sendMessage(formattedMessage);
            }
        }

        // Guardar en base de datos
        plugin.getDatabaseManager().logStaffChat(
            sender.getUniqueId(),
            sender.getUsername(),
            message,
            server
        );

        // Enviar a Discord si está habilitado
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffChatMessage(
                sender.getUsername(), 
                processedMessage,  // Mensaje con menciones procesadas
                server
            );
        }
    }
    
    /**
     * Obtiene el rango del jugador desde los permisos
     */
    private String getRankFromPlayer(Player player) {
        if (player.hasPermission("astrostaff.rank.manager")) return "Manager";
        if (player.hasPermission("astrostaff.rank.admin")) return "Admin";
        if (player.hasPermission("astrostaff.rank.moderator")) return "Moderador";
        if (player.hasPermission("astrostaff.rank.helper")) return "Helper";
        return "Staff";
    }

    /**
     * Procesa las menciones en el mensaje para convertirlas a formato Discord
     * @param message Mensaje original
     * @return Mensaje con menciones procesadas
     */
    private String processMentions(String message) {
        if (!plugin.getConfigManager().allowRoleMentions() && 
            !plugin.getConfigManager().allowUserMentions()) {
            return message;
        }

        Matcher matcher = mentionPattern.matcher(message);
        StringBuffer result = new StringBuffer();
        
        Map<String, String> roleMentions = plugin.getConfigManager().getRoleMentions();

        while (matcher.find()) {
            String mention = matcher.group(1).toLowerCase();
            
            // Verificar si es una mención de rol configurada
            if (plugin.getConfigManager().allowRoleMentions() && roleMentions.containsKey(mention)) {
                String roleId = roleMentions.get(mention);
                
                // Formato especial para @everyone
                if (mention.equals("everyone")) {
                    matcher.appendReplacement(result, "@everyone");
                } else {
                    matcher.appendReplacement(result, "<@&" + roleId + ">");
                }
            } 
            // Si no es un rol, intentar como mención de usuario (se procesará en Discord)
            else if (plugin.getConfigManager().allowUserMentions()) {
                // Mantener el formato @usuario para que Discord lo procese
                matcher.appendReplacement(result, "@" + mention);
            } 
            else {
                // Si no hay permisos, mantener el texto original
                matcher.appendReplacement(result, "@" + mention);
            }
        }
        
        matcher.appendTail(result);
        return result.toString();
    }

    public void broadcastToStaff(String message) {
        Component component = LegacyComponentSerializer.legacyAmpersand().deserialize(
            plugin.getConfigManager().getPrefix() + message
        );

        for (Player player : plugin.getServer().getAllPlayers()) {
            if (player.hasPermission("astrostaff.staff")) {
                player.sendMessage(component);
            }
        }
    }

    public void removePlayer(UUID uuid) {
        staffChatEnabled.remove(uuid);
    }
}