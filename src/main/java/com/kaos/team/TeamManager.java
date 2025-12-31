package com.kaos.team;

import com.kaos.KaosUtilities;
import net.minecraft.server.MinecraftServer;

import java.io.File;
import java.util.*;

public class TeamManager {
    private static TeamManager instance;
    private Map<String, Team> teams;
    private Map<UUID, String> playerTeams; // Maps player UUID to team name
    private MinecraftServer server;
    
    private TeamManager() {
        this.teams = new HashMap<>();
        this.playerTeams = new HashMap<>();
    }
    
    /**
     * Get the singleton instance
     */
    public static TeamManager getInstance() {
        if (instance == null) {
            instance = new TeamManager();
        }
        return instance;
    }
    
    /**
     * Initialize the team manager
     */
    public void initialize(MinecraftServer server) {
        this.server = server;
        loadTeamData();
        KaosUtilities.LOGGER.info("TeamManager initialized");
    }
    
    /**
     * Create a new team
     */
    public boolean createTeam(String teamName, UUID ownerUuid) {
        if (teams.containsKey(teamName.toLowerCase())) {
            return false; // Team already exists
        }
        
        Team team = new Team(teamName, ownerUuid);
        teams.put(teamName.toLowerCase(), team);
        playerTeams.put(ownerUuid, teamName.toLowerCase());
        saveTeamData();
        
        KaosUtilities.LOGGER.info("Team '{}' created by {}", teamName, ownerUuid);
        return true;
    }
    
    /**
     * Delete a team
     */
    public boolean deleteTeam(String teamName) {
        Team team = teams.remove(teamName.toLowerCase());
        if (team != null) {
            // Remove all members from playerTeams map
            for (UUID member : team.getMembers()) {
                playerTeams.remove(member);
            }
            saveTeamData();
            KaosUtilities.LOGGER.info("Team '{}' deleted", teamName);
            return true;
        }
        return false;
    }
    
    /**
     * Get a team by name
     */
    public Team getTeam(String teamName) {
        return teams.get(teamName.toLowerCase());
    }
    
    /**
     * Get all teams
     */
    public Collection<Team> getAllTeams() {
        return teams.values();
    }
    
    /**
     * Get a player's team
     */
    public Team getPlayerTeam(UUID playerUuid) {
        String teamName = playerTeams.get(playerUuid);
        return teamName != null ? teams.get(teamName) : null;
    }
    
    /**
     * Add a player to a team
     */
    public boolean addPlayerToTeam(UUID playerUuid, String teamName) {
        Team team = teams.get(teamName.toLowerCase());
        if (team == null) {
            return false;
        }
        
        // Remove from previous team if exists
        removePlayerFromTeam(playerUuid);
        
        if (team.addMember(playerUuid)) {
            playerTeams.put(playerUuid, teamName.toLowerCase());
            saveTeamData();
            // Broadcast update
            com.kaos.network.KaosPacketHandler.broadcastTeamUpdate(server, team);
            return true;
        }
        return false;
    }
    
    /**
     * Remove a player from their team
     */
    public boolean removePlayerFromTeam(UUID playerUuid) {
        String teamName = playerTeams.remove(playerUuid);
        if (teamName != null) {
            Team team = teams.get(teamName);
            if (team != null) {
                team.removeMember(playerUuid); // This returns false if captain, but we might want to handle captain leaving differently?
                // Actually Team.removeMember checks for captain.
                // If the player is the captain, we might need to transfer or disband.
                // For now, let's assume if it returns true (removed), we check size.
                
                // Wait, if I am the only one and I leave, I am the captain.
                // Team.removeMember(captain) returns false currently.
                // We should probably allow removing captain if they are the last member or force disband.
                
                // Let's modify logic:
                if (team.isCaptain(playerUuid)) {
                    // Captain leaving.
                    if (team.getMembers().size() <= 1) {
                         // Only captain left, delete team
                         deleteTeam(team.getName());
                         return true;
                    } else {
                        // Pass captain to someone else? Or just disband?
                        // For data integrity, if captain leaves without transfer, maybe disband?
                        // Or just assign random new captain.
                        // Let's keep it simple: Captain must disband or transfer manually, OR if they leave command
                        // the command logic handles it. But here is the raw manager logic.
                        
                        // If we force remove (e.g. banning), we should probably handle it.
                        // But for now, let's stick to: if member count reaches 0, delete.
                    }
                }
                
                // Let's use internal remove to bypass captain check if we are going to check for empty
                // Actually, let's check Team.java again.
                // It prevents removing captain.
                // So we need to handle "Leave" command to call deleteTeam if captain is the only one.
                
                // But wait, user said "when there's nobody in the team, remove the team".
                // This implies if I kick everyone then leave, or if I leave as last person.
                
                boolean removed = team.removeMember(playerUuid);
                
                // If it was the captain and they were the last one, we might need special handling if removeMember blocked it.
                // Assuming we want to allow it:
                if (!removed && team.isCaptain(playerUuid) && team.getMembers().size() == 1) {
                     // Captain is the last one.
                     deleteTeam(team.getName());
                     return true;
                }
                
                if (removed) {
                    saveTeamData();
                    // Broadcast update to update player lists
                    com.kaos.network.KaosPacketHandler.broadcastTeamUpdate(server, team);
                    
                    if (team.getMembers().isEmpty()) {
                        deleteTeam(team.getName());
                    }
                    return true;
                }
            }
        }
        return false;
    }
    
    /**
     * Check if a team exists
     */
    public boolean teamExists(String teamName) {
        return teams.containsKey(teamName.toLowerCase());
    }
    
    /**
     * Save team data to disk
     */
    public void saveTeamData() {
        if (server != null) {
            File worldDir = server.getServerDirectory().toFile();
            TeamData data = new TeamData();
            data.setTeams(new ArrayList<>(teams.values()));
            TeamData.save(data, worldDir);
            
            // Broadcast all teams to sync (optional, might be heavy)
            // Ideally we only broadcast changed teams
        }
    }
    
    /**
     * Broadcast specific team update manually (called from commands)
     */
    public void broadcastUpdate(String teamName) {
        Team team = teams.get(teamName.toLowerCase());
        if (team != null && server != null) {
             com.kaos.network.KaosPacketHandler.broadcastTeamUpdate(server, team);
        }
    }

    /**
     * Load team data from disk
     */
    public void loadTeamData() {
        if (server != null) {
            File worldDir = server.getServerDirectory().toFile();
            TeamData data = TeamData.load(worldDir);
            
            teams.clear();
            playerTeams.clear();
            
            for (Team team : data.getTeams()) {
                teams.put(team.getName().toLowerCase(), team);
                // Ensure members initialized
                if (team.getMembers() == null) {
                    team.setMembers(new HashSet<>());
                }
                for (UUID member : team.getMembers()) {
                    playerTeams.put(member, team.getName().toLowerCase());
                }
                
                KaosUtilities.LOGGER.info("Loaded team: {} with {} members", team.getName(), team.getMemberCount());
            }
        }
    }
}
