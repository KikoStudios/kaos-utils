package com.kaos.dimension;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.kaos.KaosUtilities;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DimensionLockData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final String DATA_FILE = "kaos-dimension-locks.json";

    private List<DimensionLock> locks;

    public DimensionLockData() {
        this.locks = new ArrayList<>();
    }

    public List<DimensionLock> getLocks() {
        return locks;
    }

    public void setLocks(List<DimensionLock> locks) {
        this.locks = locks;
    }

    /**
     * Save dimension lock data to file
     */
    public static void save(DimensionLockData data, File worldDir) {
        if (worldDir == null) {
            KaosUtilities.LOGGER.error("World directory is null; cannot save dimension lock data");
            return;
        }

        File dataFile = new File(worldDir, DATA_FILE);
        File parent = dataFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            KaosUtilities.LOGGER.error("Failed to create directory for dimension lock data at {}",
                    parent.getAbsolutePath());
            return;
        }

        try (FileWriter writer = new FileWriter(dataFile)) {
            GSON.toJson(data, writer);
            KaosUtilities.LOGGER.info("Dimension lock data saved");
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to save dimension lock data", e);
        }
    }

    /**
     * Load dimension lock data from file
     */
    public static DimensionLockData load(File worldDir) {
        if (worldDir == null) {
            KaosUtilities.LOGGER.error("World directory is null; cannot load dimension lock data");
            return new DimensionLockData();
        }

        File dataFile = new File(worldDir, DATA_FILE);
        if (!dataFile.exists()) {
            return new DimensionLockData();
        }

        try (FileReader reader = new FileReader(dataFile)) {
            DimensionLockData data = GSON.fromJson(reader, DimensionLockData.class);
            KaosUtilities.LOGGER.info("Dimension lock data loaded");
            return data != null ? data : new DimensionLockData();
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to load dimension lock data", e);
            return new DimensionLockData();
        }
    }
}
