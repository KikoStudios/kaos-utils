package com.kaos.config;

public class NotificationConfig {
    private boolean broadcastTimerStart;
    private boolean broadcastTimerPause;
    private boolean broadcastTimerReset;
    private boolean broadcastDimensionUnlock;
    private boolean soundEnabled;
    private String soundType;
    private boolean titleEnabled;
    private String chatPrefix;
    
    public NotificationConfig() {
        // Default values
        this.broadcastTimerStart = true;
        this.broadcastTimerPause = true;
        this.broadcastTimerReset = true;
        this.broadcastDimensionUnlock = true;
        this.soundEnabled = true;
        this.soundType = "ENTITY_PLAYER_LEVELUP";
        this.titleEnabled = true;
        this.chatPrefix = "§6[KAOS]§r";
    }
    
    // Getters and setters
    
    public boolean isBroadcastTimerStart() {
        return broadcastTimerStart;
    }
    
    public void setBroadcastTimerStart(boolean broadcastTimerStart) {
        this.broadcastTimerStart = broadcastTimerStart;
    }
    
    public boolean isBroadcastTimerPause() {
        return broadcastTimerPause;
    }
    
    public void setBroadcastTimerPause(boolean broadcastTimerPause) {
        this.broadcastTimerPause = broadcastTimerPause;
    }
    
    public boolean isBroadcastTimerReset() {
        return broadcastTimerReset;
    }
    
    public void setBroadcastTimerReset(boolean broadcastTimerReset) {
        this.broadcastTimerReset = broadcastTimerReset;
    }
    
    public boolean isBroadcastDimensionUnlock() {
        return broadcastDimensionUnlock;
    }
    
    public void setBroadcastDimensionUnlock(boolean broadcastDimensionUnlock) {
        this.broadcastDimensionUnlock = broadcastDimensionUnlock;
    }
    
    public boolean isSoundEnabled() {
        return soundEnabled;
    }
    
    public void setSoundEnabled(boolean soundEnabled) {
        this.soundEnabled = soundEnabled;
    }
    
    public String getSoundType() {
        return soundType;
    }
    
    public void setSoundType(String soundType) {
        this.soundType = soundType;
    }
    
    public boolean isTitleEnabled() {
        return titleEnabled;
    }
    
    public void setTitleEnabled(boolean titleEnabled) {
        this.titleEnabled = titleEnabled;
    }
    
    public String getChatPrefix() {
        return chatPrefix;
    }
    
    public void setChatPrefix(String chatPrefix) {
        this.chatPrefix = chatPrefix;
    }
}
