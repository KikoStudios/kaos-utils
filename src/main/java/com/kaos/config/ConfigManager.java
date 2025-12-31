package com.kaos.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.kaos.KaosUtilities;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = "kaos-config.json";
    
    private static ConfigManager instance;
    private KaosConfig config;
    private File configFile;
    
    private ConfigManager() {
        this.config = new KaosConfig();
    }
    
    /**
     * Get the singleton instance
     */
    public static ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }
    
    /**
     * Initialize the config manager
     */
    public void initialize(File configDir) {
        this.configFile = new File(configDir, CONFIG_FILE);
        loadConfig();
        KaosUtilities.LOGGER.info("ConfigManager initialized");
    }
    
    /**
     * Get the current configuration
     */
    public KaosConfig getConfig() {
        return config;
    }
    
    /**
     * Save configuration to file
     */
    public void saveConfig() {
        try (FileWriter writer = new FileWriter(configFile)) {
            GSON.toJson(config, writer);
            KaosUtilities.LOGGER.info("Configuration saved");
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to save configuration", e);
        }
    }
    
    /**
     * Load configuration from file
     */
    public void loadConfig() {
        if (!configFile.exists()) {
            // Create default config
            saveConfig();
            return;
        }
        
        try (FileReader reader = new FileReader(configFile)) {
            KaosConfig loadedConfig = GSON.fromJson(reader, KaosConfig.class);
            if (loadedConfig != null) {
                this.config = loadedConfig;
            }
            KaosUtilities.LOGGER.info("Configuration loaded");
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to load configuration", e);
        }
    }
    
    /**
     * Reload configuration from file
     */
    public void reloadConfig() {
        loadConfig();
    }
}
