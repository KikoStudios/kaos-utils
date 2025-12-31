package com.kaos.team;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeamInviteManager {
    private static TeamInviteManager instance;
    private final Map<UUID, TeamInvite> pendingInvites = new HashMap<>(); // Key: Invited Player UUID

    private TeamInviteManager() {}

    public static TeamInviteManager getInstance() {
        if (instance == null) {
            instance = new TeamInviteManager();
        }
        return instance;
    }

    public void createInvite(ServerPlayer inviter, ServerPlayer invited, String teamName) {
        TeamInvite invite = new TeamInvite(inviter.getUUID(), invited.getUUID(), teamName);
        pendingInvites.put(invited.getUUID(), invite);

        // Send clickable message
        Component acceptBtn = Component.literal("[ACCEPT]")
            .withStyle(Style.EMPTY
                .withColor(ChatFormatting.GREEN)
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/player team accept"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to join " + teamName))));

        Component declineBtn = Component.literal("[DECLINE]")
            .withStyle(Style.EMPTY
                .withColor(ChatFormatting.RED)
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/player team decline"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to decline invite"))));

        Component message = Component.literal("\n")
            .append(Component.literal("================================\n").withStyle(ChatFormatting.GOLD))
            .append(Component.literal("TEAM INVITE\n").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
            .append(Component.literal(inviter.getName().getString() + " invited you to join team: " + teamName + "\n\n").withStyle(ChatFormatting.WHITE))
            .append(acceptBtn)
            .append(Component.literal("  "))
            .append(declineBtn)
            .append(Component.literal("\n\nInvite expires in 5 minutes.\n").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("================================").withStyle(ChatFormatting.GOLD));

        invited.sendSystemMessage(message);
        inviter.sendSystemMessage(Component.literal("§a[KAOS] Invite sent to " + invited.getName().getString()));
    }

    public TeamInvite getInvite(UUID playerUuid) {
        TeamInvite invite = pendingInvites.get(playerUuid);
        if (invite != null && invite.isExpired()) {
            pendingInvites.remove(playerUuid);
            return null;
        }
        return invite;
    }

    public void removeInvite(UUID playerUuid) {
        pendingInvites.remove(playerUuid);
    }
}
