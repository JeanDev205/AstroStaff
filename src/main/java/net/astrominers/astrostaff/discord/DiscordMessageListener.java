package net.astrominers.astrostaff.discord;

import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class DiscordMessageListener extends ListenerAdapter {

    private final AstroStaff plugin;

    public DiscordMessageListener(AstroStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        // Ignorar mensajes del bot mismo
        if (event.getAuthor().isBot() && !plugin.getConfigManager().shouldForwardBotMessages()) {
            return;
        }

        // Verificar si el mensaje es del canal de staff chat
        String staffChatChannelId = plugin.getConfigManager().getStaffChatChannelId();
        if (staffChatChannelId == null || staffChatChannelId.isEmpty()) {
            return;
        }

        if (!event.getChannel().getId().equals(staffChatChannelId)) {
            return;
        }

        Message message = event.getMessage();
        String content = message.getContentDisplay();
        
        // Ignorar mensajes vacíos
        if (content.trim().isEmpty()) {
            return;
        }

        Member member = event.getMember();
        String username = member != null ? member.getEffectiveName() : event.getAuthor().getName();
        
        // Obtener el color del rol más alto (si tiene)
        String roleColor = "&7"; // Color por defecto
        if (member != null && member.getColor() != null) {
            java.awt.Color color = member.getColor();
            // Convertir a formato Minecraft (&x&R&R&G&G&B&B)
            roleColor = String.format("&x&%s&%s&%s&%s&%s&%s",
                Integer.toHexString(color.getRed() / 16),
                Integer.toHexString(color.getRed() % 16),
                Integer.toHexString(color.getGreen() / 16),
                Integer.toHexString(color.getGreen() % 16),
                Integer.toHexString(color.getBlue() / 16),
                Integer.toHexString(color.getBlue() % 16)
            );
        }

        // Procesar menciones de jugadores de Minecraft
        String processedContent = processMentionsFromDiscord(content);

        // Formato del mensaje para Minecraft (PERSONALIZABLE)
        String minecraftFormat = plugin.getConfigManager().getDiscordToMinecraftFormat()
            .replace("{username}", username)
            .replace("{message}", processedContent)
            .replace("{role_color}", roleColor);
        
        // Agregar prefijo si existe
        String prefix = plugin.getConfigManager().getPrefix();
        if (!minecraftFormat.startsWith(prefix)) {
            minecraftFormat = prefix + minecraftFormat;
        }

        Component formattedMessage = LegacyComponentSerializer.legacyAmpersand()
            .deserialize(minecraftFormat);

        // Enviar a todos los staff en Minecraft
        for (Player player : plugin.getServer().getAllPlayers()) {
            if (player.hasPermission("astrostaff.chat")) {
                player.sendMessage(formattedMessage);
            }
        }

        // Guardar en la base de datos
        plugin.getDatabaseManager().logStaffChat(
            java.util.UUID.randomUUID(), // UUID temporal para mensajes de Discord
            "Discord:" + username,
            content,
            "Discord"
        );

        plugin.getLogger().info("[Discord -> Minecraft] " + username + ": " + content);
    }
    
    /**
     * Procesa menciones de jugadores de Minecraft en mensajes de Discord
     * Convierte @usuario a formato destacado si el jugador está conectado
     */
    private String processMentionsFromDiscord(String content) {
        if (!plugin.getConfigManager().allowMinecraftMentions()) {
            return content;
        }
        
        // Buscar menciones tipo @username
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("@(\\w+)");
        java.util.regex.Matcher matcher = pattern.matcher(content);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String mentionedName = matcher.group(1);
            
            // Verificar si hay un jugador conectado con ese nombre
            java.util.Optional<Player> playerOpt = plugin.getServer().getPlayer(mentionedName);
            
            if (playerOpt.isPresent()) {
                // Jugador encontrado, resaltar la mención
                matcher.appendReplacement(result, "&e&l@" + mentionedName + "&r");
            } else {
                // Jugador no encontrado, dejar como está
                matcher.appendReplacement(result, "@" + mentionedName);
            }
        }
        
        matcher.appendTail(result);
        return result.toString();
    }
}