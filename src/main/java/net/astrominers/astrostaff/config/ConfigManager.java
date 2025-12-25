package net.astrominers.astrostaff.config;

import net.astrominers.astrostaff.AstroStaff;
import org.yaml.snakeyaml.Yaml;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

public class ConfigManager {

    private final AstroStaff plugin;
    private Map<String, Object> config;
    private File configFile;

    public ConfigManager(AstroStaff plugin) {
        this.plugin = plugin;
        this.configFile = new File(plugin.getDataDirectory().toFile(), "config.yml");
    }

    public void loadConfig() {
        if (!configFile.exists()) {
            saveDefaultConfig();
        }

        try (InputStream input = new FileInputStream(configFile)) {
            Yaml yaml = new Yaml();
            config = yaml.load(input);
        } catch (IOException e) {
            plugin.getLogger().error("Error cargando configuración", e);
        }
    }

    private void saveDefaultConfig() {
        try {
            if (!plugin.getDataDirectory().toFile().exists()) {
                plugin.getDataDirectory().toFile().mkdirs();
            }

            try (InputStream in = plugin.getClass().getClassLoader().getResourceAsStream("config.yml")) {
                if (in != null) {
                    Files.copy(in, configFile.toPath());
                } else {
                    plugin.getLogger().error("No se encontró config.yml en el JAR, creando uno básico.");
                    createBasicConfig(); 
                }
            }
        } catch (IOException e) {
            plugin.getLogger().error("Error creando configuración por defecto", e);
        }
    }

    private void createBasicConfig() {
        try {
            configFile.createNewFile();
            Map<String, Object> defaultConfig = getDefaultConfigMap();
            try (Writer writer = new FileWriter(configFile)) {
                Yaml yaml = new Yaml();
                yaml.dump(defaultConfig, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private String getStringSafe(Map<String, Object> map, String key) {
        if (map == null || !map.containsKey(key)) return "";
        Object val = map.get(key);
        return val != null ? String.valueOf(val) : "";
    }

    private int getIntSafe(Map<String, Object> map, String key, int def) {
        if (map == null || !map.containsKey(key)) return def;
        Object val = map.get(key);
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(val));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public String getMessage(String key) {
        Map<String, Object> messages = (Map<String, Object>) config.get("messages");
        String message = getStringSafe(messages, key);
        // No reemplazar & aquí, dejar que MessageUtil lo maneje
        return message;
    }

    public String getPrefix() {
        return getMessage("prefix");
    }
    
    public boolean useMiniMessage() {
        Map<String, Object> messages = (Map<String, Object>) config.get("messages");
        return messages != null && (boolean) messages.getOrDefault("use_minimessage", false);
    }

    // Discord
    public boolean isDiscordEnabled() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return discord != null && (boolean) discord.getOrDefault("enabled", false);
    }

    public String getDiscordToken() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "token");
    }

    public String getDiscordGuildId() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "guild-id");
    }

    public String getStaffLogsChannel() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "staff-logs-channel");
    }

    public String getStaffChatChannelId() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "staffchat_channel_id");
    }
    
    public boolean shouldForwardBotMessages() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return discord != null && (boolean) discord.getOrDefault("forward_bot_messages", false);
    }
    
    public String getActivityType() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "activity_type");
    }
    
    public String getActivity() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "activity");
    }
    
    // Embeds
    public boolean useEmbeds() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return false;
        Map<String, Object> embeds = (Map<String, Object>) discord.get("embeds");
        return embeds != null && (boolean) embeds.getOrDefault("use_embeds", false);
    }
    
    public String getStaffChatColor() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return "0x00ff00";
        Map<String, Object> embeds = (Map<String, Object>) discord.get("embeds");
        return getStringSafe(embeds, "staffchat_color");
    }
    
    public String getEmbedFooter() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return "Powered by AstroStaff";
        Map<String, Object> embeds = (Map<String, Object>) discord.get("embeds");
        return getStringSafe(embeds, "footer");
    }
    
    public String getStaffChatEmbedTitle() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "staffchat_embed_title");
    }

    public String getReportsChannel() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        return getStringSafe(discord, "reports-channel");
    }

    // Menciones
    public boolean allowRoleMentions() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return false;
        Map<String, Object> mentions = (Map<String, Object>) discord.get("mentions");
        return mentions != null && (boolean) mentions.getOrDefault("allow_role_mentions", true);
    }
    
    public boolean allowUserMentions() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return false;
        Map<String, Object> mentions = (Map<String, Object>) discord.get("mentions");
        return mentions != null && (boolean) mentions.getOrDefault("allow_user_mentions", true);
    }
    
    public Map<String, String> getRoleMentions() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return new HashMap<>();
        Map<String, Object> mentions = (Map<String, Object>) discord.get("mentions");
        if (mentions == null) return new HashMap<>();
        
        Object rolesObj = mentions.get("roles");
        if (rolesObj instanceof Map) {
            Map<String, String> roles = new HashMap<>();
            ((Map<String, Object>) rolesObj).forEach((k, v) -> roles.put(k, String.valueOf(v)));
            return roles;
        }
        return new HashMap<>();
    }

    // Base de datos
    public String getDatabaseType() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getStringSafe(db, "type");
    }

    public String getDatabaseHost() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getStringSafe(db, "host");
    }

    public int getDatabasePort() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getIntSafe(db, "port", 3306);
    }

    public String getDatabaseName() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getStringSafe(db, "database");
    }

    public String getDatabaseUsername() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getStringSafe(db, "username");
    }

    public String getDatabasePassword() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getStringSafe(db, "password");
    }

    public String getDatabaseProperties() {
        Map<String, Object> db = (Map<String, Object>) config.get("database");
        return getStringSafe(db, "properties");
    }

    // Staff Chat
    public String getStaffChatFormat() {
        Map<String, Object> sc = (Map<String, Object>) config.get("staff-chat");
        return getStringSafe(sc, "minecraft_format");
    }
    
    public String getDiscordToMinecraftFormat() {
        Map<String, Object> sc = (Map<String, Object>) config.get("staff-chat");
        return getStringSafe(sc, "discord_to_minecraft_format");
    }
    
    public String getDiscordPrefix() {
        Map<String, Object> sc = (Map<String, Object>) config.get("staff-chat");
        return getStringSafe(sc, "discord_prefix");
    }
    
    public String getDiscordSimpleFormat() {
        Map<String, Object> sc = (Map<String, Object>) config.get("staff-chat");
        String format = getStringSafe(sc, "discord_simple_format");
        // Si está vacío, usar formato por defecto
        if (format == null || format.isEmpty()) {
            return "**[StaffChat]** {username} @ {server}: {message}";
        }
        return format;
    }
    
    // Mensajes de Discord
    public String getDiscordMessage(String type, String key) {
        Map<String, Object> messages = (Map<String, Object>) config.get("discord-messages");
        if (messages == null) return "";
        
        Object typeObj = messages.get(type);
        if (typeObj == null) return "";
        
        // Si es un String directo (como "footer"), devolverlo
        if (typeObj instanceof String) {
            return (String) typeObj;
        }
        
        // Si es un Map (como "staff-connected"), obtener la key
        if (typeObj instanceof Map) {
            Map<String, Object> typeMessages = (Map<String, Object>) typeObj;
            return getStringSafe(typeMessages, key);
        }
        
        return "";
    }
    
    // Avatares
    public boolean showPlayerHeads() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return true;
        Map<String, Object> avatars = (Map<String, Object>) discord.get("avatars");
        return avatars != null && (boolean) avatars.getOrDefault("show_player_heads", true);
    }
    
    public String getAvatarService() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return "https://minotar.net/avatar/{username}/64";
        Map<String, Object> avatars = (Map<String, Object>) discord.get("avatars");
        return avatars != null ? getStringSafe(avatars, "avatar_service") : "https://minotar.net/avatar/{username}/64";
    }
    
    public boolean allowMinecraftMentions() {
        Map<String, Object> discord = (Map<String, Object>) config.get("discord");
        if (discord == null) return false;
        Map<String, Object> mentions = (Map<String, Object>) discord.get("mentions");
        return mentions != null && (boolean) mentions.getOrDefault("allow_minecraft_mentions", true);
    }

    // Sesiones
    public boolean isAutoStartSessions() {
        Map<String, Object> sessions = (Map<String, Object>) config.get("sessions");
        return sessions != null && (boolean) sessions.getOrDefault("auto-start", true);
    }

    public int getMinSessionTimeMinutes() {
        Map<String, Object> sessions = (Map<String, Object>) config.get("sessions");
        return getIntSafe(sessions, "min-time-minutes", 5);
    }

    public int getAfkTimeoutMinutes() {
        Map<String, Object> sessions = (Map<String, Object>) config.get("sessions");
        return getIntSafe(sessions, "afk-timeout-minutes", 15);
    }

    // Reportes
    public int getTopWeeklyDisplay() {
        Map<String, Object> reports = (Map<String, Object>) config.get("reports");
        return getIntSafe(reports, "top-weekly-display", 10);
    }

    public double getMinimumTimeHours() {
        Map<String, Object> reports = (Map<String, Object>) config.get("reports");
        if (reports == null) return 1.0;
        Object value = reports.get("minimum-time-hours");
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return 1.0;
    }

    private Map<String, Object> getDefaultConfigMap() {
        Map<String, Object> config = new LinkedHashMap<>();
        return config;
    }
}