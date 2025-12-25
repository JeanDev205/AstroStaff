package net.astrominers.astrostaff.managers;

import com.velocitypowered.api.proxy.Player;
import net.astrominers.astrostaff.AstroStaff;
import net.astrominers.astrostaff.models.StaffMember;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class StaffManager {

    private final AstroStaff plugin;
    private final Map<UUID, StaffMember> staffMembers;
    private final Map<UUID, Boolean> vanishedStaff;

    public StaffManager(AstroStaff plugin) {
        this.plugin = plugin;
        this.staffMembers = new ConcurrentHashMap<>();
        this.vanishedStaff = new ConcurrentHashMap<>();
    }

    public boolean isStaff(Player player) {
        return player.hasPermission("astrostaff.staff");
    }

    public void loadStaff(Player player) {
        if (!isStaff(player)) return;

        StaffMember member = new StaffMember(
            player.getUniqueId(),
            player.getUsername(),
            getRankFromPermissions(player)
        );
        
        staffMembers.put(player.getUniqueId(), member);
        
        plugin.getDatabaseManager().saveStaff(
            player.getUniqueId(),
            player.getUsername(),
            member.getRank()
        );
    }

    private String getRankFromPermissions(Player player) {
        if (player.hasPermission("astrostaff.rank.manager")) return "Manager";
        if (player.hasPermission("astrostaff.rank.admin")) return "Admin";
        if (player.hasPermission("astrostaff.rank.moderator")) return "Moderador";
        if (player.hasPermission("astrostaff.rank.helper")) return "Helper";
        return "Staff";
    }

    public void unloadStaff(UUID uuid) {
        staffMembers.remove(uuid);
        vanishedStaff.remove(uuid);
    }

    public StaffMember getStaffMember(UUID uuid) {
        return staffMembers.get(uuid);
    }

    public Collection<StaffMember> getOnlineStaff() {
        return staffMembers.values();
    }

    public int getOnlineStaffCount() {
        return staffMembers.size();
    }

    // Vanish management
    public void setVanished(UUID uuid, boolean vanished) {
        vanishedStaff.put(uuid, vanished);
    }

    public boolean isVanished(UUID uuid) {
        return vanishedStaff.getOrDefault(uuid, false);
    }

    public void toggleVanish(UUID uuid) {
        boolean current = isVanished(uuid);
        setVanished(uuid, !current);
    }

    // Activity logging
    public void logActivity(Player player, String action, String details) {
        plugin.getDatabaseManager().logActivity(
            player.getUniqueId(),
            player.getUsername(),
            action,
            details,
            player.getCurrentServer().map(s -> s.getServerInfo().getName()).orElse("unknown")
        );
    }
}