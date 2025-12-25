package net.astrominers.astrostaff.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.text.SimpleDateFormat;
import java.util.*;

public class StaffNotesCommand implements SimpleCommand {

    private final AstroStaff plugin;

    public StaffNotesCommand(AstroStaff plugin) {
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

        if (!player.hasPermission("astrostaff.notes")) {
            sendMessage(player, plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        if (args.length < 2) {
            sendMessage(player, "&cUso: /staffnotes <jugador> <nota>");
            sendMessage(player, "&cUso: /staffnotes view <jugador>");
            return;
        }

        String subCommand = args[0].toLowerCase();

        if (subCommand.equals("view")) {
            viewNotes(player, args[1]);
        } else {
            // Primer argumento es el jugador, el resto es la nota
            addNote(player, args[0], String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
        }
    }

    private void addNote(Player player, String targetName, String note) {
        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);
        
        UUID targetUuid;
        if (targetOpt.isPresent()) {
            targetUuid = targetOpt.get().getUniqueId();
        } else {
            sendMessage(player, "&cJugador no encontrado. Asegúrate de que esté conectado.");
            return;
        }

        plugin.getDatabaseManager().addNote(
            targetUuid,
            note,
            player.getUniqueId(),
            player.getUsername()
        );

        sendMessage(player, "&aNota añadida para &e" + targetName + "&a.");
        
        // Log en Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendStaffActivity(
                player.getUsername(),
                "Nota añadida",
                String.format("Staff: %s | Nota: %s", targetName, note)
            );
        }
    }

    private void viewNotes(Player player, String targetName) {
        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);
        
        UUID targetUuid;
        if (targetOpt.isPresent()) {
            targetUuid = targetOpt.get().getUniqueId();
        } else {
            sendMessage(player, "&cJugador no encontrado. Asegúrate de que esté conectado.");
            return;
        }

        List<Map<String, Object>> notes = plugin.getDatabaseManager().getNotes(targetUuid);

        if (notes.isEmpty()) {
            sendMessage(player, "&cNo hay notas para este staff member.");
            return;
        }

        sendMessage(player, "");
        sendMessage(player, "&8&m                                    ");
        sendMessage(player, "&6&lNotas de Staff: &e" + targetName);
        sendMessage(player, "");

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        
        for (Map<String, Object> noteData : notes) {
            String note = (String) noteData.get("note");
            String addedBy = (String) noteData.get("added_by");
            long timestamp = (long) noteData.get("timestamp");
            
            String date = sdf.format(new Date(timestamp));
            
            sendMessage(player, "&7[&e" + date + "&7] &8(&f" + addedBy + "&8)");
            sendMessage(player, "  &f" + note);
            sendMessage(player, "");
        }

        sendMessage(player, "&8&m                                    ");
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("astrostaff.notes");
    }

    private void sendMessage(Player player, String message) {
        player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(message));
    }
}