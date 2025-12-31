package com.kaos.dimension;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class DimensionLock {
    private String dimensionKey;
    private long lockDurationTicks;  // Changed from seconds to ticks
    private long remainingTicks;     // Changed from unlockTimeMillis to remainingTicks
    private boolean enabled;
    
    public DimensionLock(String dimensionKey, long lockDurationSeconds) {
        this.dimensionKey = dimensionKey;
        this.lockDurationTicks = lockDurationSeconds * 20; // Convert seconds to ticks
        this.remainingTicks = this.lockDurationTicks;
        this.enabled = true;
    }
    
    // For JSON deserialization
    public DimensionLock() {
        this.enabled = true;
    }
    
    // Getters and setters
    
    public String getDimensionKey() {
        return dimensionKey;
    }
    
    public void setDimensionKey(String dimensionKey) {
        this.dimensionKey = dimensionKey;
    }
    
    public long getLockDurationTicks() {
        return lockDurationTicks;
    }
    
    public void setLockDurationTicks(long lockDurationTicks) {
        this.lockDurationTicks = lockDurationTicks;
    }
    
    public long getRemainingTicks() {
        return remainingTicks;
    }
    
    public void setRemainingTicks(long remainingTicks) {
        this.remainingTicks = remainingTicks;
    }
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    /**
     * Tick the lock (called every game tick when timer is running)
     */
    public void tick() {
        if (enabled && remainingTicks > 0) {
            remainingTicks--;
        }
    }
    
    /**
     * Check if the dimension is currently locked
     */
    public boolean isLocked() {
        return enabled && remainingTicks > 0;
    }
    
    /**
     * Get remaining time in seconds
     */
    public long getRemainingSeconds() {
        return remainingTicks / 20;
    }
    
    /**
     * Get lock duration in seconds
     */
    public long getLockDurationSeconds() {
        return lockDurationTicks / 20;
    }
    
    /**
     * Check if this lock matches a dimension key
     */
    public boolean matchesDimension(ResourceKey<Level> dimension) {
        return dimension.location().toString().equals(dimensionKey);
    }
    
    /**
     * Check if this lock matches a dimension key string
     */
    public boolean matchesDimension(String dimensionKeyString) {
        return dimensionKey.equals(dimensionKeyString);
    }

    /**
     * Reset the lock to its initial duration
     */
    public void reset() {
        this.remainingTicks = this.lockDurationTicks;
        this.enabled = true;
    }
}
