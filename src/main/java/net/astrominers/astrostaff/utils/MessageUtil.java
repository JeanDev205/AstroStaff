package net.astrominers.astrostaff.utils;

import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Utilidad para manejar mensajes con soporte para MiniMessage y Legacy (&)
 * Detecta automáticamente el formato del mensaje
 */
public class MessageUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    
    private final AstroStaff plugin;
    private final boolean useMiniMessage;

    public MessageUtil(AstroStaff plugin) {
        this.plugin = plugin;
        this.useMiniMessage = plugin.getConfigManager().useMiniMessage();
    }

    /**
     * Parsea un mensaje al formato Component
     * Detecta automáticamente si es MiniMessage o Legacy
     */
    public Component parse(String message) {
        if (message == null || message.isEmpty()) {
            return Component.empty();
        }

        // Si el usuario tiene habilitado MiniMessage en config
        if (useMiniMessage) {
            // Detectar si el mensaje contiene tags de MiniMessage
            if (containsMiniMessageTags(message)) {
                return MINI_MESSAGE.deserialize(message);
            }
        }

        // Por defecto, usar formato legacy (&)
        return LEGACY.deserialize(message);
    }

    /**
     * Parsea un mensaje con variables reemplazadas
     */
    public Component parse(String message, Object... replacements) {
        String processed = message;
        
        // Reemplazar variables (formato {variable})
        for (int i = 0; i < replacements.length - 1; i += 2) {
            String key = "{" + replacements[i] + "}";
            String value = String.valueOf(replacements[i + 1]);
            processed = processed.replace(key, value);
        }

        return parse(processed);
    }

    /**
     * Detecta si un mensaje contiene tags de MiniMessage
     */
    private boolean containsMiniMessageTags(String message) {
        return message.contains("<") && message.contains(">") &&
               (message.contains("<gradient") || 
                message.contains("<color") || 
                message.contains("<rainbow") ||
                message.contains("<bold") ||
                message.contains("<italic") ||
                message.contains("<underlined") ||
                message.contains("<strikethrough") ||
                message.contains("<obfuscated") ||
                message.contains("<hover") ||
                message.contains("<click"));
    }

    /**
     * Convierte un mensaje legacy (&) a MiniMessage
     */
    public static String legacyToMiniMessage(String legacy) {
        return legacy
            .replace("&0", "<black>")
            .replace("&1", "<dark_blue>")
            .replace("&2", "<dark_green>")
            .replace("&3", "<dark_aqua>")
            .replace("&4", "<dark_red>")
            .replace("&5", "<dark_purple>")
            .replace("&6", "<gold>")
            .replace("&7", "<gray>")
            .replace("&8", "<dark_gray>")
            .replace("&9", "<blue>")
            .replace("&a", "<green>")
            .replace("&b", "<aqua>")
            .replace("&c", "<red>")
            .replace("&d", "<light_purple>")
            .replace("&e", "<yellow>")
            .replace("&f", "<white>")
            .replace("&l", "<bold>")
            .replace("&m", "<strikethrough>")
            .replace("&n", "<underlined>")
            .replace("&o", "<italic>")
            .replace("&r", "<reset>");
    }

    /**
     * Obtiene el prefijo del plugin parseado
     */
    public Component getPrefix() {
        return parse(plugin.getConfigManager().getPrefix());
    }

    /**
     * Envía un mensaje con prefijo
     */
    public Component withPrefix(String message) {
        return Component.text()
            .append(getPrefix())
            .append(parse(message))
            .build();
    }
}