package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier; // IMPORTANTE
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.util.concurrent.CompletableFuture;

public class StaffChatCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffChatCommand(AstroStaff plugin) {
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

        if (!player.hasPermission("astrostaff.chat")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        if (args.length == 0) {
            plugin.getStaffChatManager().toggleStaffChat(player.getUniqueId());
            boolean enabled = plugin.getStaffChatManager().isInStaffChat(player.getUniqueId());
            
            notifyBackendToggle(player, enabled);
            
            if (enabled) {
                sendMessage(player, "&aStaff Chat &l&nACTIVADO");
                sendMessage(player, "&7Ahora todos tus mensajes irán al staff chat.");
            } else {
                sendMessage(player, "&cStaff Chat &l&nDESACTIVADO");
            }
            return;
        }

        String message = String.join(" ", args);
        CompletableFuture.runAsync(() -> {
            try {
                plugin.getStaffChatManager().sendStaffMessage(player, message);
            } catch (Exception e) {
                plugin.getLogger().error("Error enviando mensaje al staff chat", e);
                sendMessage(player, "&cError enviando mensaje.");
            }
        });
    }

    private void notifyBackendToggle(Player player, boolean enabled) {
        player.getCurrentServer().ifPresent(server -> {
            try {
                com.google.common.io.ByteArrayDataOutput out = com.google.common.io.ByteStreams.newDataOutput();
                out.writeUTF("ToggleStaffChat");
                out.writeBoolean(enabled);
                
                // --- CORRECCIÓN AQUÍ ---
                server.sendPluginMessage(
                    MinecraftChannelIdentifier.create("astrostaff", "main"), // <--- ESTO ES LO QUE FALLABA
                    out.toByteArray()
                );
                
            } catch (Exception e) {
                plugin.getLogger().error("Error notificando toggle al backend", e);
            }
        });
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.chat");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
            plugin.getConfigManager().getPrefix() + message
        ));
    }
}