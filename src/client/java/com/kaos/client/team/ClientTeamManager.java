package com.kaos.client.team;

import com.kaos.team.Team;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

@Environment(EnvType.CLIENT)
public class ClientTeamManager {
    private static ClientTeamManager instance;
    private Map<String, Team> teams;
    private Map<UUID, String> playerTeams; // Maps player UUID to team name
    
    private ClientTeamManager() {
        this.teams = new HashMap<>();
        this.playerTeams = new HashMap<>();
    }
    
    public static ClientTeamManager getInstance() {
        if (instance == null) {
            instance = new ClientTeamManager();
        }
        return instance;
    }
    
    /**
     * Update team data from server
     */
    public void updateTeam(Team team) {
        String teamNameLower = team.getName().toLowerCase();
        
        // Remove old mapping if exists
        Team oldTeam = teams.get(teamNameLower);
        if (oldTeam != null) {
             for (UUID member : oldTeam.getMembers()) {
                 playerTeams.remove(member);
             }
        }
        
        teams.put(teamNameLower, team);
        
        // Update member mappings
        for (UUID member : team.getMembers()) {
            playerTeams.put(member, teamNameLower);
        }
    }
    
    public Team getPlayerTeam(UUID playerUuid) {
        String teamName = playerTeams.get(playerUuid);
        return teamName != null ? teams.get(teamName) : null;
    }
    
    public Collection<Team> getAllTeams() {
        return teams.values();
    }
}
