package com.kaos.client.network;

import com.kaos.KaosUtilities;
import com.kaos.client.team.ClientTeamManager;
import com.kaos.network.TeamSyncPayload;
import com.kaos.team.Team;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.HashSet;

@Environment(EnvType.CLIENT)
public class ClientKaosPacketHandler {
    
    public static void register() {
         ClientPlayNetworking.registerGlobalReceiver(TeamSyncPayload.TYPE, ClientKaosPacketHandler::handleTeamSync);
    }
    
    private static void handleTeamSync(TeamSyncPayload payload, ClientPlayNetworking.Context context) {
        // Run on client thread
        context.client().execute(() -> {
            // Reconstruct Team object
            Team team = new Team(payload.teamName(), null); // Captain unknown/irrelevant for display on client
            team.setTeamColor(payload.teamColor());
            team.setRemoveBackground(payload.removeBackground());
            
            // Handle Icon
            if (payload.hasIcon()) {
                if (payload.isRawData()) {
                    // TODO: Handle raw byte data for local files
                    // We need a texture manager to convert bytes to texture
                    com.kaos.client.render.TeamIconRenderer.getInstance().cacheIconData(payload.teamName(), payload.iconData());
                    team.setIconUrl("local_data");
                } else {
                    team.setIconUrl(payload.iconUrl());
                }
            }
            
            // Set members
            team.setMembers(new HashSet<>(payload.members()));
            
            // Update manager
            ClientTeamManager.getInstance().updateTeam(team);
        });
    }
}
