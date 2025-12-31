package com.kaos.network;

import com.kaos.KaosUtilities;
import com.kaos.team.Team;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class KaosPacketHandler {
    
    public static void register() {
         PayloadTypeRegistry.playS2C().register(TeamSyncPayload.TYPE, TeamSyncPayload.CODEC);
    }
    
    /**
     * Send team update to a specific player
     */
    public static void sendTeamUpdate(ServerPlayer player, Team team) {
        if (team == null) return;
        ServerPlayNetworking.send(player, TeamSyncPayload.fromTeam(team));
    }
    
    /**
     * Broadcast team update to all players
     */
    public static void broadcastTeamUpdate(MinecraftServer server, Team team) {
        if (team == null || server == null) return;
        TeamSyncPayload payload = TeamSyncPayload.fromTeam(team);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
