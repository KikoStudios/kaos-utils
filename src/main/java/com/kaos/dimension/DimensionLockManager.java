package com.kaos.dimension;

import com.kaos.KaosUtilities;
import com.kaos.util.TimeParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DimensionLockManager {
    private static DimensionLockManager instance;
    private Map<String, DimensionLock> locks;
    private MinecraftServer server;

    private DimensionLockManager() {
        this.locks = new HashMap<>();
    }

    private File getDataDirectory() {
        if (server == null) {
            return null;
        }

        File dataDir = server.getWorldPath(LevelResource.ROOT).resolve("data/kaos").toFile();
        if (!dataDir.exists() && !dataDir.mkdirs()) {
            KaosUtilities.LOGGER.warn("Could not create KAOS data directory at {}. Falling back to server directory.",
                    dataDir.getAbsolutePath());
            dataDir = server.getServerDirectory().toFile();
        }
        return dataDir;
    }

    private File getLegacyDataDirectory() {
        return server != null ? server.getServerDirectory().toFile() : null;
    }

    /**
     * Get the singleton instance
     */
    public static DimensionLockManager getInstance() {
        if (instance == null) {
            instance = new DimensionLockManager();
        }
        return instance;
    }

    /**
     * Initialize the dimension lock manager
     */
    public void initialize(MinecraftServer server) {
        this.server = server;
        loadLockData();
        KaosUtilities.LOGGER.info("DimensionLockManager initialized");
    }

    /**
     * Lock a dimension for a specified duration
     * 
     * @param dimensionKey Dimension identifier (e.g., "minecraft:the_nether" or
     *                     just "nether")
     * @param timeString   Time string (e.g., "10d 5h 20s")
     * @return true if locked successfully
     */
    public boolean lockDimension(String dimensionKey, String timeString) {
        // Resolve dimension name aliases
        dimensionKey = resolveDimensionName(dimensionKey);

        long durationSeconds = TimeParser.parseToSeconds(timeString);
        KaosUtilities.LOGGER.info("Parsing time string '{}' -> {} seconds", timeString, durationSeconds);

        if (durationSeconds < 0) {
            return false;
        }

        DimensionLock lock = new DimensionLock(dimensionKey, durationSeconds);
        locks.put(dimensionKey, lock);

        saveLockData();
        KaosUtilities.LOGGER.info("Dimension {} locked for {} ({} ticks)",
                dimensionKey, timeString, lock.getLockDurationTicks());
        return true;
    }

    /**
     * Tick all dimension locks (called when game timer is running)
     */
    public void tickLocks() {
        for (DimensionLock lock : locks.values()) {
            boolean wasLocked = lock.isLocked();
            lock.tick();
            boolean isLocked = lock.isLocked();

            // Check if lock just expired
            if (wasLocked && !isLocked) {
                String displayName = getDimensionDisplayName(lock.getDimensionKey());

                // Broadcast Unlock Event
                com.kaos.util.NotificationManager.broadcastEvent(
                        server,
                        "§a§lUNLOCKED!",
                        "§e" + displayName + " is now open!",
                        "minecraft:entity.player.levelup");

                com.kaos.util.NotificationManager.broadcastMessage(
                        server,
                        "§a[KAOS] §e" + displayName + " §ahas been unlocked!");

                KaosUtilities.LOGGER.info("Dimension {} unlocked via timer", lock.getDimensionKey());
            }
        }

        // Remove expired locks
        locks.entrySet().removeIf(entry -> !entry.getValue().isLocked());
    }

    /**
     * Resolve dimension name aliases to full resource keys
     * Allows users to type "nether" instead of "minecraft:the_nether"
     */
    private String resolveDimensionName(String input) {
        if (input == null) {
            return input;
        }

        String lower = input.toLowerCase().trim();

        // If it already contains a colon, assume it's a full resource key
        if (lower.contains(":")) {
            return lower;
        }

        // Map simple names to full resource keys
        switch (lower) {
            case "nether":
                return "minecraft:the_nether";
            case "end":
                return "minecraft:the_end";
            case "overworld":
                return "minecraft:overworld";
            default:
                // If not recognized, assume it's a modded dimension and add minecraft: prefix
                return "minecraft:" + lower;
        }
    }

    /**
     * Unlock a dimension manually
     */
    public boolean unlockDimension(String dimensionKey) {
        // Resolve dimension name aliases
        dimensionKey = resolveDimensionName(dimensionKey);

        DimensionLock removed = locks.remove(dimensionKey);
        if (removed != null) {
            saveLockData();
            KaosUtilities.LOGGER.info("Dimension {} unlocked", dimensionKey);
            return true;
        }
        return false;
    }

    /**
     * Check if a dimension is locked
     */
    public boolean isDimensionLocked(ResourceKey<Level> dimension) {
        String dimensionKey = dimension.location().toString();
        return isDimensionLocked(dimensionKey);
    }

    /**
     * Check if a dimension is locked by key string
     */
    public boolean isDimensionLocked(String dimensionKey) {
        DimensionLock lock = locks.get(dimensionKey);
        if (lock == null) {
            return false;
        }

        // Check if lock has expired
        if (!lock.isLocked()) {
            locks.remove(dimensionKey);
            saveLockData();
            return false;
        }

        return true;
    }

    /**
     * Get remaining time for a locked dimension
     */
    public long getRemainingSeconds(String dimensionKey) {
        DimensionLock lock = locks.get(dimensionKey);
        return lock != null ? lock.getRemainingSeconds() : 0;
    }

    /**
     * Get formatted remaining time
     */
    public String getFormattedRemainingTime(String dimensionKey) {
        long remaining = getRemainingSeconds(dimensionKey);
        return TimeParser.formatSeconds(remaining);
    }

    /**
     * Get all active locks
     */
    public List<DimensionLock> getAllLocks() {
        // Remove expired locks
        locks.entrySet().removeIf(entry -> !entry.getValue().isLocked());
        return new ArrayList<>(locks.values());
    }

    /**
     * Clear all dimension locks
     */
    public void clearAllLocks() {
        locks.clear();
        saveLockData();

        // Also delete the lock file to ensure clean state
        if (server != null) {
            File dataDir = getDataDirectory();
            File lockFile = dataDir != null ? new File(dataDir, DimensionLockData.DATA_FILE) : null;
            if (lockFile != null && lockFile.exists()) {
                lockFile.delete();
                KaosUtilities.LOGGER.info("Deleted dimension lock file");
            }

            File legacyDir = getLegacyDataDirectory();
            File legacyFile = legacyDir != null ? new File(legacyDir, DimensionLockData.DATA_FILE) : null;
            if (legacyFile != null && legacyFile.exists() && (lockFile == null || !legacyFile.equals(lockFile))) {
                legacyFile.delete();
                KaosUtilities.LOGGER.info("Deleted legacy dimension lock file");
            }
        }

        KaosUtilities.LOGGER.info("All dimension locks cleared");
    }

    /**
     * Reset all dimension locks to their initial duration
     */
    public void resetAllLocks() {
        for (DimensionLock lock : locks.values()) {
            lock.reset();
        }
        saveLockData();
        KaosUtilities.LOGGER.info("All dimension locks reset to initial duration");
    }

    /**
     * Apply default dimension locks from config
     */
    public void applyDefaultLocks(Map<String, String> defaultLocks) {
        for (Map.Entry<String, String> entry : defaultLocks.entrySet()) {
            lockDimension(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Get dimension display name
     */
    public String getDimensionDisplayName(String dimensionKey) {
        switch (dimensionKey) {
            case "minecraft:the_nether":
                return "The Nether";
            case "minecraft:the_end":
                return "The End";
            case "minecraft:overworld":
                return "Overworld";
            default:
                return dimensionKey;
        }
    }

    /**
     * Save dimension lock data to disk
     */
    public void saveLockData() {
        if (server != null) {
            File worldDir = getDataDirectory();
            if (worldDir == null) {
                KaosUtilities.LOGGER.error("No data directory available; skipping dimension lock save");
                return;
            }
            DimensionLockData data = new DimensionLockData();
            data.setLocks(new ArrayList<>(locks.values()));
            DimensionLockData.save(data, worldDir);
        }
    }

    /**
     * Load dimension lock data from disk
     */
    public void loadLockData() {
        if (server != null) {
            File dataDir = getDataDirectory();
            if (dataDir == null) {
                KaosUtilities.LOGGER.error("No data directory available; skipping dimension lock load");
                return;
            }

            File targetFile = new File(dataDir, DimensionLockData.DATA_FILE);
            File legacyDir = getLegacyDataDirectory();
            File legacyFile = legacyDir != null ? new File(legacyDir, DimensionLockData.DATA_FILE) : null;

            DimensionLockData data;
            if (targetFile.exists()) {
                data = DimensionLockData.load(dataDir);
            } else if (legacyFile != null && legacyFile.exists() && (legacyFile.getParentFile() != null)) {
                data = DimensionLockData.load(legacyFile.getParentFile());
                DimensionLockData.save(data, dataDir);
                KaosUtilities.LOGGER.info("Migrated dimension lock data from legacy location {}",
                        legacyFile.getAbsolutePath());
            } else {
                data = new DimensionLockData();
            }

            locks.clear();
            for (DimensionLock lock : data.getLocks()) {
                // Only load locks that haven't expired
                if (lock.isLocked()) {
                    locks.put(lock.getDimensionKey(), lock);
                }
            }
        }
    }
}
