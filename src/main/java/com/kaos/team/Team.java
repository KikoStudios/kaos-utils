package com.kaos.team;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Team {
    private String name;
    private UUID captain;  // Team captain (creator)
    private Set<UUID> members;
    private long createdTime;
    
    // Team customization
    private String iconUrl;  // URL to team icon (optional)
    private String teamColor;  // Hex color for team (e.g., "#FF5733")
    private boolean removeBackground;  // Apply background removal to icon
    
    public Team(String name, UUID captain) {
        this.name = name;
        this.captain = captain;
        this.members = new HashSet<>();
        this.members.add(captain);  // Captain is also a member
        this.createdTime = System.currentTimeMillis();
        this.teamColor = generateRandomColor();  // Default random color
        this.removeBackground = false;
    }
    
    // For JSON deserialization
    public Team() {
        this.members = new HashSet<>();
    }
    
    // Getters and setters
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public UUID getCaptain() {
        return captain;
    }
    
    public void setCaptain(UUID captain) {
        this.captain = captain;
    }
    
    public Set<UUID> getMembers() {
        return members;
    }
    
    public void setMembers(Set<UUID> members) {
        this.members = members;
    }
    
    public long getCreatedTime() {
        return createdTime;
    }
    
    public void setCreatedTime(long createdTime) {
        this.createdTime = createdTime;
    }
    
    /**
     * Add a member to the team
     */
    public boolean addMember(UUID playerUuid) {
        if (!members.contains(playerUuid)) {
            members.add(playerUuid);
            return true;
        }
        return false;
    }
    
    /**
     * Remove a member from the team
     */
    public boolean removeMember(UUID playerUuid) {
        if (playerUuid.equals(captain)) {
            // Allow removing captain ONLY if they are the last member (team disbanding implicitly)
            if (members.size() > 1) {
                return false; // Cannot leave if other members exist (must transfer first)
            }
        }
        return members.remove(playerUuid);
    }
    
    /**
     * Check if a player is a member
     */
    public boolean isMember(UUID playerUuid) {
        return members.contains(playerUuid);
    }
    
    /**
     * Check if a player is the captain
     */
    public boolean isCaptain(UUID playerUuid) {
        return captain != null && captain.equals(playerUuid);
    }
    
    /**
     * Get the number of members
     */
    public int getMemberCount() {
        return members.size();
    }
    
    /**
     * Get members as a list (for compatibility)
     */
    public List<UUID> getMembersList() {
        return new ArrayList<>(members);
    }
    
    // Team customization getters/setters
    
    public String getIconUrl() {
        return iconUrl;
    }
    
    public void setIconUrl(String iconUrl) {
        this.iconUrl = iconUrl;
    }
    
    public String getTeamColor() {
        return teamColor;
    }
    
    public void setTeamColor(String teamColor) {
        this.teamColor = teamColor;
    }
    
    public boolean isRemoveBackground() {
        return removeBackground;
    }
    
    public void setRemoveBackground(boolean removeBackground) {
        this.removeBackground = removeBackground;
    }
    
    /**
     * Generate a random hex color
     */
    private String generateRandomColor() {
        String[] colors = {
            "#FF5733", "#33FF57", "#3357FF", "#FF33F5", "#F5FF33",
            "#33FFF5", "#FF8C33", "#8C33FF", "#33FF8C", "#FF3333"
        };
        return colors[(int) (Math.random() * colors.length)];
    }
}
