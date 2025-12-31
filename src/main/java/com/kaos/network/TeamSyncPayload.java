package com.kaos.network;

import com.kaos.KaosUtilities;
import com.kaos.team.Team;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record TeamSyncPayload(String teamName, String teamColor, boolean hasIcon, boolean isRawData, String iconUrl, byte[] iconData, boolean removeBackground, List<UUID> members) implements CustomPacketPayload {
    
    public static final Type<TeamSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kaos", "sync_team_data"));
    
    public static final StreamCodec<FriendlyByteBuf, TeamSyncPayload> CODEC = CustomPacketPayload.codec(TeamSyncPayload::write, TeamSyncPayload::new);

    public TeamSyncPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(), 
             buf.readUtf(), buf.readByteArray(), buf.readBoolean(), 
             buf.readList(b -> b.readUUID()));
    }
    
    // Constructor for creating payload from Team object
    public static TeamSyncPayload fromTeam(Team team) {
        String teamName = team.getName();
        String teamColor = team.getTeamColor() != null ? team.getTeamColor() : "#FFFFFF";
        String iconUrl = team.getIconUrl();
        boolean removeBackground = team.isRemoveBackground();
        List<UUID> members = team.getMembersList();
        
        boolean hasIcon = false;
        boolean isRawData = false;
        byte[] iconData = new byte[0];
        String finalUrl = "";
        
        boolean isLocalFile = iconUrl != null && !iconUrl.startsWith("http");
        
        if (iconUrl != null && !iconUrl.isEmpty()) {
            if (isLocalFile) {
                try {
                    File file = new File(iconUrl);
                    if (file.exists() && file.isFile()) {
                        byte[] fileBytes = Files.readAllBytes(file.toPath());
                        if (fileBytes.length <= 1048576) {
                            hasIcon = true;
                            isRawData = true;
                            iconData = fileBytes;
                        }
                    }
                } catch (IOException e) {
                    KaosUtilities.LOGGER.error("Failed to read team icon file", e);
                }
            } else {
                hasIcon = true;
                isRawData = false;
                finalUrl = iconUrl;
            }
        }
        
        return new TeamSyncPayload(teamName, teamColor, hasIcon, isRawData, finalUrl, iconData, removeBackground, members);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(teamName);
        buf.writeUtf(teamColor);
        buf.writeBoolean(hasIcon);
        buf.writeBoolean(isRawData);
        buf.writeUtf(iconUrl != null ? iconUrl : "");
        buf.writeByteArray(iconData != null ? iconData : new byte[0]);
        buf.writeBoolean(removeBackground);
        buf.writeCollection(members, (b, uuid) -> b.writeUUID(uuid));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
