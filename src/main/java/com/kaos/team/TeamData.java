package com.kaos.team;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.kaos.KaosUtilities;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class TeamData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DATA_FILE = "kaos-teams.json";
    
    private List<Team> teams;
    
    public TeamData() {
        this.teams = new ArrayList<>();
    }
    
    public List<Team> getTeams() {
        return teams;
    }
    
    public void setTeams(List<Team> teams) {
        this.teams = teams;
    }
    
    /**
     * Save team data to file
     */
    public static void save(TeamData data, File worldDir) {
        File dataFile = new File(worldDir, DATA_FILE);
        try (FileWriter writer = new FileWriter(dataFile)) {
            GSON.toJson(data, writer);
            KaosUtilities.LOGGER.info("Team data saved");
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to save team data", e);
        }
    }
    
    /**
     * Load team data from file
     */
    public static TeamData load(File worldDir) {
        File dataFile = new File(worldDir, DATA_FILE);
        if (!dataFile.exists()) {
            return new TeamData();
        }
        
        try (FileReader reader = new FileReader(dataFile)) {
            TeamData data = GSON.fromJson(reader, TeamData.class);
            KaosUtilities.LOGGER.info("Team data loaded");
            return data != null ? data : new TeamData();
        } catch (IOException e) {
            KaosUtilities.LOGGER.error("Failed to load team data", e);
            return new TeamData();
        }
    }
}
