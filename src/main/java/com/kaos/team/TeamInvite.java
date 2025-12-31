package com.kaos.team;

import java.util.UUID;

public class TeamInvite {
    private final UUID inviterId;
    private final UUID invitedPlayerId;
    private final String teamName;
    private final long timestamp;
    private static final long EXPIRY_MS = 5 * 60 * 1000; // 5 minutes

    public TeamInvite(UUID inviterId, UUID invitedPlayerId, String teamName) {
        this.inviterId = inviterId;
        this.invitedPlayerId = invitedPlayerId;
        this.teamName = teamName;
        this.timestamp = System.currentTimeMillis();
    }

    public boolean isExpired() {
        return System.currentTimeMillis() - timestamp > EXPIRY_MS;
    }

    public UUID getInviterId() {
        return inviterId;
    }

    public UUID getInvitedPlayerId() {
        return invitedPlayerId;
    }

    public String getTeamName() {
        return teamName;
    }
}
