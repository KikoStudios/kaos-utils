package com.kaos.timer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.kaos.KaosUtilities;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class TimerData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DATA_FILE = "kaos-timers.json";
    
    private long elapsedTicks;
    private boolean running;
    private long startTime;
    
    public TimerData() {
        this.elapsedTicks = 0;
        this.running = false;
        this.startTime = 0;
    }
    
    public long getElapsedTicks() {
        return elapsedTicks;
    }
    
    public void setElapsedTicks(long elapsedTicks) {
        this.elapsedTicks = elapsedTicks;
    }
    
    public boolean isRunning() {
        return running;
    }
    
    public void setRunning(boolean running) {
        this.running = running;
    }
    
    public long getStartTime() {
        return startTime;
    }
    
    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }
    
    /**
     * Save timer data to file
     */
    public static void save(TimerData data, File worldDir) {
        File dataFile = new File(worldDir, DATA_FILE);
        try (FileWriter writer = new FileWriter(dataFile)) {
            GSON.toJson(data, writer);
            KaosUtilities.LOGGER.info("Timer data saved");
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to save timer data", e);
        }
    }
    
    /**
     * Load timer data from file
     */
    public static TimerData load(File worldDir) {
        File dataFile = new File(worldDir, DATA_FILE);
        if (!dataFile.exists()) {
            return new TimerData();
        }
        
        try (FileReader reader = new FileReader(dataFile)) {
            TimerData data = GSON.fromJson(reader, TimerData.class);
            KaosUtilities.LOGGER.info("Timer data loaded");
            return data != null ? data : new TimerData();
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to load timer data", e);
            return new TimerData();
        }
    }
}
