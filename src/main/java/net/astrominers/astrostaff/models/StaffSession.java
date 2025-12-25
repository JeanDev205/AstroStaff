package net.astrominers.astrostaff.models;

import java.util.UUID;

public class StaffSession {
    
    private final UUID uuid;
    private final String username;
    private final long startTime;
    private final String serverJoined;
    private long endTime;
    private String serverLeft;
    private long duration;

    public StaffSession(UUID uuid, String username, long startTime, String serverJoined) {
        this.uuid = uuid;
        this.username = username;
        this.startTime = startTime;
        this.serverJoined = serverJoined;
        this.endTime = 0;
        this.duration = 0;
    }

    public void end(String serverLeft) {
        this.endTime = System.currentTimeMillis();
        this.serverLeft = serverLeft;
        this.duration = endTime - startTime;
    }

    // Getters
    public UUID getUuid() {
        return uuid;
    }

    public String getUsername() {
        return username;
    }

    public long getStartTime() {
        return startTime;
    }

    public String getServerJoined() {
        return serverJoined;
    }

    public long getEndTime() {
        return endTime;
    }

    public String getServerLeft() {
        return serverLeft;
    }

    public long getDuration() {
        return duration;
    }

    public boolean isActive() {
        return endTime == 0;
    }
}