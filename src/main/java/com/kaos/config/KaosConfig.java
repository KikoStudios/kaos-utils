package com.kaos.config;

import java.util.HashMap;
import java.util.Map;

public class KaosConfig {
    private boolean timerAutoStart;
    private boolean timerPersistent;
    private int timerDisplayInterval; // In ticks
    private boolean teamsEnabled;
    private int maxTeamSize;
    private boolean allowTeamPvp;

    // Dimension lock settings
    private boolean dimensionLockEnabled;
    private boolean lockDimensionsOnTimerStart;
    private Map<String, String> defaultDimensionLocks; // dimension -> time string

    // Notification settings
    private NotificationConfig notifications;

    // Permissions settings
    private String trustedPlayerName; // Player name that can use kaos commands without being admin

    public KaosConfig() {
        // Default values
        this.timerAutoStart = false;
        this.timerPersistent = true;
        this.timerDisplayInterval = 20; // 1 second
        this.teamsEnabled = true;
        this.maxTeamSize = 10;
        this.allowTeamPvp = false;

        // Dimension lock defaults - NO default locks, admins must set them manually
        this.dimensionLockEnabled = true;
        this.lockDimensionsOnTimerStart = true;
        this.defaultDimensionLocks = new HashMap<>();
        // No default dimension locks - admins configure these via commands

        // Notification defaults
        this.notifications = new NotificationConfig();

        // Permission defaults
        this.trustedPlayerName = ""; // Empty = disabled
    }

    // Getters and setters

    public boolean isTimerAutoStart() {
        return timerAutoStart;
    }

    public void setTimerAutoStart(boolean timerAutoStart) {
        this.timerAutoStart = timerAutoStart;
    }

    public boolean isTimerPersistent() {
        return timerPersistent;
    }

    public void setTimerPersistent(boolean timerPersistent) {
        this.timerPersistent = timerPersistent;
    }

    public int getTimerDisplayInterval() {
        return timerDisplayInterval;
    }

    public void setTimerDisplayInterval(int timerDisplayInterval) {
        this.timerDisplayInterval = timerDisplayInterval;
    }

    public boolean isTeamsEnabled() {
        return teamsEnabled;
    }

    public void setTeamsEnabled(boolean teamsEnabled) {
        this.teamsEnabled = teamsEnabled;
    }

    public int getMaxTeamSize() {
        return maxTeamSize;
    }

    public void setMaxTeamSize(int maxTeamSize) {
        this.maxTeamSize = maxTeamSize;
    }

    public boolean isAllowTeamPvp() {
        return allowTeamPvp;
    }

    public void setAllowTeamPvp(boolean allowTeamPvp) {
        this.allowTeamPvp = allowTeamPvp;
    }

    public boolean isDimensionLockEnabled() {
        return dimensionLockEnabled;
    }

    public void setDimensionLockEnabled(boolean dimensionLockEnabled) {
        this.dimensionLockEnabled = dimensionLockEnabled;
    }

    public boolean isLockDimensionsOnTimerStart() {
        return lockDimensionsOnTimerStart;
    }

    public void setLockDimensionsOnTimerStart(boolean lockDimensionsOnTimerStart) {
        this.lockDimensionsOnTimerStart = lockDimensionsOnTimerStart;
    }

    public Map<String, String> getDefaultDimensionLocks() {
        return defaultDimensionLocks;
    }

    public void setDefaultDimensionLocks(Map<String, String> defaultDimensionLocks) {
        this.defaultDimensionLocks = defaultDimensionLocks;
    }

    public NotificationConfig getNotifications() {
        return notifications;
    }

    public void setNotifications(NotificationConfig notifications) {
        this.notifications = notifications;
    }

    // Lobby Settings
    private LobbyConfig lobby = new LobbyConfig();

    public LobbyConfig getLobby() {
        return lobby;
    }

    public void setLobby(LobbyConfig lobby) {
        this.lobby = lobby;
    }

    /**
     * Get the trusted player name (player who can use /kaos commands without being
     * admin)
     */
    public String getTrustedPlayerName() {
        return trustedPlayerName;
    }

    /**
     * Set the trusted player name
     */
    public void setTrustedPlayerName(String trustedPlayerName) {
        this.trustedPlayerName = trustedPlayerName != null ? trustedPlayerName : "";
    }

    public static class LobbyConfig {
        private String structurePath = "kaos:lobby"; // Resource Location or File Path

        public String getStructurePath() {
            return structurePath;
        }

        public void setStructurePath(String structurePath) {
            this.structurePath = structurePath;
        }
    }
}
