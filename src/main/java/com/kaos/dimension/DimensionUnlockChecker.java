package com.kaos.dimension;

import com.kaos.KaosUtilities;
import com.kaos.config.ConfigManager;
import com.kaos.config.KaosConfig;
import com.kaos.util.NotificationManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

import java.util.HashMap;
import java.util.Map;

public class DimensionUnlockChecker {

    private static final Map<String, Boolean> previousLockStates = new HashMap<>();
    private static int tickCounter = 0;
    private static final int CHECK_INTERVAL = 20; // Check every second

    /**
     * Register the dimension unlock checker
     */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(DimensionUnlockChecker::onServerTick);
    }

    /**
     * Called every server tick
     */
    private static void onServerTick(MinecraftServer server) {
        // Only check unlocks when the game timer is actually running
        if (!com.kaos.timer.TimerManager.getInstance().getMainTimer().isRunning()) {
            return;
        }

        tickCounter++;

        // Only check every second
        if (tickCounter >= CHECK_INTERVAL) {
            tickCounter = 0;
            checkDimensionUnlocks(server);
        }
    }

    /**
     * Check if any dimensions have unlocked
     */
    private static void checkDimensionUnlocks(MinecraftServer server) {
        DimensionLockManager lockManager = DimensionLockManager.getInstance();
        KaosConfig config = ConfigManager.getInstance().getConfig();

        // Check common dimensions
        checkDimension(server, lockManager, config, "minecraft:the_nether", "§c§l🔥 THE NETHER UNLOCKED 🔥",
                "§eYou can now enter the Nether dimension!");
        checkDimension(server, lockManager, config, "minecraft:the_end", "§d§l✨ THE END UNLOCKED ✨",
                "§eThe End dimension is now accessible!");
    }

    /**
     * Check a specific dimension for unlock
     */
    private static void checkDimension(MinecraftServer server, DimensionLockManager lockManager, KaosConfig config,
            String dimensionKey, String title, String subtitle) {
        boolean currentlyLocked = lockManager.isDimensionLocked(dimensionKey);
        Boolean wasLocked = previousLockStates.get(dimensionKey);

        // If it was locked before and is now unlocked, broadcast
        if (wasLocked != null && wasLocked && !currentlyLocked) {
            if (config.getNotifications().isBroadcastDimensionUnlock()) {
                if (config.getNotifications().isTitleEnabled()) {
                    NotificationManager.broadcastEvent(
                            server,
                            title,
                            subtitle,
                            "minecraft:ui.toast.challenge_complete");
                }

                String dimensionName = lockManager.getDimensionDisplayName(dimensionKey);
                NotificationManager.broadcastMessage(
                        server,
                        config.getNotifications().getChatPrefix() + " §a" + dimensionName + " is now unlocked!");
            }

            KaosUtilities.LOGGER.info("Dimension {} unlocked", dimensionKey);
        }

        // Update state
        previousLockStates.put(dimensionKey, currentlyLocked);
    }

    /**
     * Reset the checker state
     */
    public static void reset() {
        previousLockStates.clear();
        tickCounter = 0;
    }
}
