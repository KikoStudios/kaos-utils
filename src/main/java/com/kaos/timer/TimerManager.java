package com.kaos.timer;

import com.kaos.KaosUtilities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.io.File;

public class TimerManager {
    private static TimerManager instance;
    private GameTimer mainTimer;
    private MinecraftServer server;
    
    private TimerManager() {
        this.mainTimer = new GameTimer();
    }
    
    /**
     * Get the singleton instance
     */
    public static TimerManager getInstance() {
        if (instance == null) {
            instance = new TimerManager();
        }
        return instance;
    }
    
    /**
     * Initialize the timer manager
     */
    public void initialize(MinecraftServer server) {
        this.server = server;
        
        // Register tick event
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
        
        // Load timer data
        loadTimerData();
        
        KaosUtilities.LOGGER.info("TimerManager initialized");
    }
    
    /**
     * Called every server tick
     */
    public void onServerTick(MinecraftServer server) {
        mainTimer.tick();
        
        // Tick dimension locks only when timer is running
        if (mainTimer.isRunning()) {
            com.kaos.dimension.DimensionLockManager.getInstance().tickLocks();
        }
    }
    
    /**
     * Get the main timer
     */
    public GameTimer getMainTimer() {
        return mainTimer;
    }
    
    /**
     * Start the main timer
     * This acts as a NEW GAME start, resetting everything.
     */
    public void startTimer() {
        // Always reset before starting a "New Game"
        resetInternal();
        
        mainTimer.start();
        
        // Apply dimension locks if configured - REMOVED to prevent overwriting manual locks
        // com.kaos.config.KaosConfig config = com.kaos.config.ConfigManager.getInstance().getConfig();
        // if (config.isDimensionLockEnabled() && config.isLockDimensionsOnTimerStart()) {
        //    com.kaos.dimension.DimensionLockManager.getInstance().applyDefaultLocks(config.getDefaultDimensionLocks());
        //    KaosUtilities.LOGGER.info("Applied default dimension locks");
        // }
        // We only want to rely on manual locks or previously set locks being reset.
        
        com.kaos.config.KaosConfig config = com.kaos.config.ConfigManager.getInstance().getConfig();
        
        // Send notifications
        if (config.getNotifications().isBroadcastTimerStart()) {
            if (config.getNotifications().isTitleEnabled()) {
                com.kaos.util.NotificationManager.broadcastEvent(
                    server,
                    "§6§l⚔ GAME STARTED ⚔",
                    "§eThe timer has begun! Good luck!",
                    config.getNotifications().getSoundType()
                );
            }
            com.kaos.util.NotificationManager.broadcastMessage(
                server,
                config.getNotifications().getChatPrefix() + " §aGame timer started!"
            );
        }
        
        KaosUtilities.LOGGER.info("Main timer started (New Game)");
    }
    
    /**
     * Stop the main timer
     */
    public void stopTimer() {
        mainTimer.stop();
        saveTimerData();
        KaosUtilities.LOGGER.info("Main timer stopped");
    }
    
    /**
     * Pause the main timer
     */
    public void pauseTimer() {
        mainTimer.pause();
        
        // Send notifications
        com.kaos.config.KaosConfig config = com.kaos.config.ConfigManager.getInstance().getConfig();
        if (config.getNotifications().isBroadcastTimerPause()) {
            if (config.getNotifications().isTitleEnabled()) {
                com.kaos.util.NotificationManager.broadcastEvent(
                    server,
                    "§e§l⏸ GAME PAUSED",
                    "§7Timer has been paused",
                    "minecraft:block.note_block.pling"
                );
            }
            com.kaos.util.NotificationManager.broadcastMessage(
                server,
                config.getNotifications().getChatPrefix() + " §eGame timer paused"
            );
        }
        
        KaosUtilities.LOGGER.info("Main timer paused");
    }
    
    /**
     * Resume the main timer
     */
    public void resumeTimer() {
        mainTimer.resume();
        KaosUtilities.LOGGER.info("Main timer resumed");
    }
    
    /**
     * Reset the main timer and dimension locks
     */
    public void resetTimer() {
        resetInternal();
        
        // Send notifications
        com.kaos.config.KaosConfig config = com.kaos.config.ConfigManager.getInstance().getConfig();
        if (config.getNotifications().isBroadcastTimerReset()) {
            if (config.getNotifications().isTitleEnabled()) {
                com.kaos.util.NotificationManager.broadcastEvent(
                    server,
                    "§c§l🔄 GAME RESET",
                    "§7Timer and locks have been reset",
                    "minecraft:entity.experience_orb.pickup"
                );
            }
            com.kaos.util.NotificationManager.broadcastMessage(
                server,
                config.getNotifications().getChatPrefix() + " §cGame timer reset"
            );
        }
        
        KaosUtilities.LOGGER.info("Main timer reset");
    }

    /**
     * Internal reset logic
     */
    private void resetInternal() {
        mainTimer.reset();
        com.kaos.dimension.DimensionLockManager.getInstance().resetAllLocks();
    }
    
    /**
     * Save timer data to disk (World Data)
     */
    public void saveTimerData() {
        if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                TimerPersistentState state = TimerPersistentState.getServerState(overworld);
                state.setElapsedTicks(mainTimer.getElapsedTicks());
                state.setRunning(mainTimer.isRunning());
                // state.setDirty() is called inside setters
            }
        }
    }
    
    /**
     * Load timer data from disk (World Data)
     */
    public void loadTimerData() {
        if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                TimerPersistentState state = TimerPersistentState.getServerState(overworld);
                mainTimer.loadFromState(state);
                KaosUtilities.LOGGER.info("Timer data loaded from World Data");
            }
        }
    }
}
