package net.astrominers.astrostaff.discord;

import net.astrominers.astrostaff.AstroStaff;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.entities.Activity;

import java.awt.Color;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class DiscordBot {

    private final AstroStaff plugin;
    private JDA jda;

    public DiscordBot(AstroStaff plugin) {
        this.plugin = plugin;
    }

    public void connect() {
        try {
            String token = plugin.getConfigManager().getDiscordToken();
            
            jda = JDABuilder.createDefault(token)
                .enableIntents(
                    GatewayIntent.GUILD_MESSAGES,
                    GatewayIntent.MESSAGE_CONTENT,
                    GatewayIntent.GUILD_MEMBERS
                )
                .addEventListeners(new DiscordMessageListener(plugin))
                .build();

            jda.awaitReady();
            
            // Configurar actividad del bot
            updateActivity();
            
            plugin.getLogger().info("Bot de Discord conectado correctamente!");
        } catch (Exception e) {
            plugin.getLogger().error("Error conectando el bot de Discord", e);
        }
    }
    
    public void updateActivity() {
        if (jda == null) return;
        
        String activityType = plugin.getConfigManager().getActivityType();
        String activityText = plugin.getConfigManager().getActivity()
            .replace("%players%", String.valueOf(plugin.getServer().getPlayerCount()));
        
        switch (activityType.toUpperCase()) {
            case "WATCHING":
                jda.getPresence().setActivity(Activity.watching(activityText));
                break;
            case "PLAYING":
                jda.getPresence().setActivity(Activity.playing(activityText));
                break;
            case "STREAMING":
                jda.getPresence().setActivity(Activity.streaming(activityText, "https://twitch.tv/astrominers"));
                break;
            default:
                jda.getPresence().setActivity(Activity.playing(activityText));
        }
    }

    public void sendStaffLog(String title, String description, Color color) {
        if (jda == null) return;

        String channelId = plugin.getConfigManager().getStaffLogsChannel();
        TextChannel channel = jda.getTextChannelById(channelId);
        
        if (channel == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setTitle("📊 " + title)
            .setDescription(description)
            .setColor(color)
            .setTimestamp(Instant.now())
            .setFooter("AstroMiners Staff System", null);

        channel.sendMessageEmbeds(embed.build()).queue();
    }

    public void sendStaffConnection(String username, boolean connected, String server) {
        String type = connected ? "staff-connected" : "staff-disconnected";
        String title = plugin.getConfigManager().getDiscordMessage(type, "title");
        String description = plugin.getConfigManager().getDiscordMessage(type, "description")
            .replace("{username}", username)
            .replace("{server}", server);
        String colorHex = plugin.getConfigManager().getDiscordMessage(type, "color");
        
        int color = Integer.decode(colorHex);
        
        EmbedBuilder embed = new EmbedBuilder()
            .setTitle(title)
            .setDescription(description)
            .setColor(color)
            .setTimestamp(Instant.now())
            .setFooter(plugin.getConfigManager().getDiscordMessage("footer", "footer"), null);
        
        // Agregar thumbnail con la cabeza del jugador
        if (plugin.getConfigManager().showPlayerHeads() && connected) {
            String avatarUrl = plugin.getConfigManager().getAvatarService()
                .replace("{username}", username);
            embed.setThumbnail(avatarUrl);
        }
        
        String channelId = plugin.getConfigManager().getStaffLogsChannel();
        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel != null) {
            channel.sendMessageEmbeds(embed.build()).queue();
        }
    }

    public void sendStaffChatMessage(String username, String message, String server) {
        if (jda == null) return;

        String channelId = plugin.getConfigManager().getStaffChatChannelId();
        if (channelId == null || channelId.isEmpty()) return;
        
        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) return;

        if (plugin.getConfigManager().useEmbeds()) {
            // Enviar como embed
            String colorHex = plugin.getConfigManager().getStaffChatColor();
            int colorInt = Integer.decode(colorHex);
            
            // Formatear el autor con el prefijo del servidor
            String authorName = username + " " + plugin.getConfigManager().getDiscordPrefix()
                .replace("{server}", server);
            
            EmbedBuilder embed = new EmbedBuilder()
                .setDescription(message)  // El mensaje ya viene con menciones procesadas
                .setColor(colorInt)
                .setTimestamp(Instant.now())
                .setFooter(plugin.getConfigManager().getEmbedFooter(), null);
            
            // Agregar avatar del jugador si está habilitado
            if (plugin.getConfigManager().showPlayerHeads()) {
                String avatarUrl = plugin.getConfigManager().getAvatarService()
                    .replace("{username}", username);
                embed.setAuthor(authorName, null, avatarUrl);
            } else {
                embed.setAuthor(authorName, null, null);
            }

            // Enviar con allowedMentions para que las menciones funcionen
            channel.sendMessageEmbeds(embed.build())
                .setAllowedMentions(java.util.Arrays.asList(
                    net.dv8tion.jda.api.entities.Message.MentionType.ROLE,
                    net.dv8tion.jda.api.entities.Message.MentionType.USER,
                    net.dv8tion.jda.api.entities.Message.MentionType.EVERYONE
                ))
                .queue();
        } else {
            // Enviar como mensaje simple usando el formato configurable
            String formattedMessage = plugin.getConfigManager().getDiscordSimpleFormat()
                .replace("{username}", username)
                .replace("{server}", server)
                .replace("{message}", message);
            
            channel.sendMessage(formattedMessage)
                .setAllowedMentions(java.util.Arrays.asList(
                    net.dv8tion.jda.api.entities.Message.MentionType.ROLE,
                    net.dv8tion.jda.api.entities.Message.MentionType.USER,
                    net.dv8tion.jda.api.entities.Message.MentionType.EVERYONE
                ))
                .queue();
        }
    }

    public void sendWeeklyReport(List<Map<String, Object>> topStaff) {
        if (jda == null) return;

        String channelId = plugin.getConfigManager().getReportsChannel();
        TextChannel channel = jda.getTextChannelById(channelId);
        
        if (channel == null) return;

        String title = plugin.getConfigManager().getDiscordMessage("weekly-report", "title");
        String description = plugin.getConfigManager().getDiscordMessage("weekly-report", "description");
        String footer = plugin.getConfigManager().getDiscordMessage("weekly-report", "footer");
        String colorHex = plugin.getConfigManager().getDiscordMessage("weekly-report", "color");
        int colorInt = Integer.decode(colorHex);

        EmbedBuilder embed = new EmbedBuilder()
            .setTitle(title)
            .setDescription(description)
            .setColor(colorInt)
            .setTimestamp(Instant.now())
            .setFooter(footer, null);

        StringBuilder ranking = new StringBuilder();
        int position = 1;
        
        // Agregar thumbnail del #1 si está habilitado
        if (plugin.getConfigManager().showPlayerHeads() && !topStaff.isEmpty()) {
            String topUsername = (String) topStaff.get(0).get("username");
            String avatarUrl = plugin.getConfigManager().getAvatarService()
                .replace("{username}", topUsername);
            embed.setThumbnail(avatarUrl);
        }
        
        for (Map<String, Object> staff : topStaff) {
            String username = (String) staff.get("username");
            long totalTime = (long) staff.get("total_time");
            
            String emoji = position == 1 ? "🥇" : position == 2 ? "🥈" : position == 3 ? "🥉" : "🏅";
            
            ranking.append(String.format("%s **#%d** - %s - %s\n",
                emoji,
                position,
                username,
                formatDuration(totalTime)
            ));
            
            position++;
        }

        embed.addField("🏆 Ranking", ranking.toString(), false);

        channel.sendMessageEmbeds(embed.build()).queue();
    }

    public void sendStaffActivity(String username, String action, String details) {
        String description = String.format("**%s** - %s\n```%s```", username, action, details);
        sendStaffLog("Actividad de Staff", description, Color.BLUE);
    }

    public void sendStaffAlert(String message, String alertedBy) {
        if (jda == null) return;

        String channelId = plugin.getConfigManager().getStaffLogsChannel();
        TextChannel channel = jda.getTextChannelById(channelId);
        
        if (channel == null) return;

        EmbedBuilder embed = new EmbedBuilder()
            .setTitle("🚨 ALERTA DE STAFF")
            .setDescription(message)
            .setColor(Color.RED)
            .addField("Alertado por", alertedBy, false)
            .setTimestamp(Instant.now())
            .setFooter("AstroMiners Staff System", null);

        channel.sendMessageEmbeds(embed.build()).queue(msg -> {
            msg.getChannel().asTextChannel().sendMessage("@here").queue();
        });
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm", hours, minutes % 60);
        } else {
            return String.format("%dm", minutes);
        }
    }

    public void shutdown() {
        if (jda != null) {
            jda.shutdown();
        }
    }
}