package com.kaos.commands;

import com.kaos.dimension.DimensionLock;
import com.kaos.dimension.DimensionLockManager;
import com.kaos.team.Team;
import com.kaos.team.TeamManager;
import com.kaos.timer.GameTimer;
import com.kaos.timer.TimerManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class PlayerCommand {

    /**
     * Register the /player command
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var playerBuilder = Commands.literal("player")
                .then(Commands.literal("info")
                        .executes(PlayerCommand::showInfo))
                .then(Commands.literal("timer")
                        .executes(PlayerCommand::showTimer))
                .then(Commands.literal("dimension")
                        .executes(PlayerCommand::showDimensions))
                .executes(PlayerCommand::showHelp);

        // Only register team commands if teams are enabled
        if (com.kaos.config.ConfigManager.getInstance().getConfig().isTeamsEnabled()) {
            playerBuilder = playerBuilder.then(Commands.literal("team")
                    .then(Commands.literal("create")
                            .then(Commands.argument("name", StringArgumentType.word())
                                    .executes(PlayerCommand::createTeam)))
                    .then(Commands.literal("delete")
                            .executes(PlayerCommand::deleteTeam))
                    .then(Commands.literal("invite")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .executes(PlayerCommand::invitePlayer)))
                    .then(Commands.literal("leave")
                            .executes(PlayerCommand::leaveTeam))
                    .then(Commands.literal("icon")
                            .then(Commands.argument("url", StringArgumentType.greedyString())
                                    .executes(PlayerCommand::setTeamIcon)))
                    .then(Commands.literal("color")
                            .then(Commands.argument("hexColor", StringArgumentType.word())
                                    .executes(PlayerCommand::setTeamColor)))
                    .then(Commands.literal("removebg")
                            .then(Commands.argument("enabled", StringArgumentType.word())
                                    .executes(PlayerCommand::setRemoveBackground)))
                    .then(Commands.literal("info")
                            .executes(PlayerCommand::teamInfo))
                    .then(Commands.literal("list")
                            .executes(PlayerCommand::listTeams)));
        }

        dispatcher.register(playerBuilder);
    }

    /**
     * Show help message
     */
    private static int showHelp(CommandContext<CommandSourceStack> context) {
        StringBuilder helpMessage = new StringBuilder();
        helpMessage.append("§6§l[KAOS Player Commands]§r\n");
        helpMessage.append("§e/player info§r - Show game information (timer & dimensions)\n");

        // Only show team commands if teams are enabled
        if (com.kaos.config.ConfigManager.getInstance().getConfig().isTeamsEnabled()) {
            helpMessage.append("§e/player team create <name>§r - Create a new team\n");
            helpMessage.append("§e/player team delete§r - Delete your team\n");
            helpMessage.append("§e/player team invite <player>§r - Invite a player to your team\n");
            helpMessage.append("§e/player team leave§r - Leave your current team\n");
            helpMessage.append("§e/player team info§r - Show your team information\n");
            helpMessage.append("§e/player team list§r - List all teams\n");
        }

        helpMessage.append("§e/player timer§r - Show the current timer\n");
        helpMessage.append("§e/player dimension§r - Show locked dimensions");

        context.getSource().sendSystemMessage(Component.literal(helpMessage.toString()));
        return 1;
    }

    /**
     * Show comprehensive game information
     */
    private static int showInfo(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        // Get timer info
        GameTimer timer = TimerManager.getInstance().getMainTimer();
        String timerStatus = timer.isRunning() ? "§aRunning" : "§cStopped";
        String timerTime = timer.getFormattedTime();

        // Get team info
        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        String teamInfo = team != null
                ? "§e" + team.getName() + "§r (§f" + team.getMemberCount() + " members§r)"
                : "§7Not in a team";

        // Get dimension locks with details
        java.util.List<DimensionLock> locks = DimensionLockManager.getInstance().getAllLocks();
        StringBuilder dimensionInfo = new StringBuilder();

        if (locks.isEmpty()) {
            dimensionInfo.append("§aAll dimensions unlocked!");
        } else {
            dimensionInfo.append("§c").append(locks.size()).append(" dimension(s) locked:\n");
            for (DimensionLock lock : locks) {
                String displayName = DimensionLockManager.getInstance().getDimensionDisplayName(lock.getDimensionKey());
                String remaining = DimensionLockManager.getInstance().getFormattedRemainingTime(lock.getDimensionKey());
                dimensionInfo.append("  §7• §c").append(displayName).append("§r: §e").append(remaining).append("\n");
            }
            // Remove last newline
            if (dimensionInfo.length() > 0 && dimensionInfo.charAt(dimensionInfo.length() - 1) == '\n') {
                dimensionInfo.setLength(dimensionInfo.length() - 1);
            }
        }

        // Send comprehensive info
        context.getSource().sendSystemMessage(
                Component.literal("§6§l═══════════════════════════════\n" +
                        "§6§l         GAME INFORMATION\n" +
                        "§6§l═══════════════════════════════\n" +
                        "\n" +
                        "§e⏱ Timer:§r " + timerStatus + "\n" +
                        "§e   Time Elapsed:§r §f" + timerTime + "\n" +
                        "\n" +
                        "§e👥 Team:§r " + teamInfo + "\n" +
                        "\n" +
                        "§e🌍 Dimensions:\n" +
                        "§r" + dimensionInfo.toString() + "\n" +
                        "\n" +
                        "§7Use §e/player timer§7, §e/player team info§7,\n" +
                        "§7or §e/player dimension§7 for more details.\n" +
                        "§6§l═══════════════════════════════"));

        return 1;
    }

    /**
     * Create a team
     */
    private static int createTeam(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        String teamName = StringArgumentType.getString(context, "name");

        if (TeamManager.getInstance().createTeam(teamName, player.getUUID())) {
            context.getSource().sendSystemMessage(
                    Component.literal("§a[KAOS] Team '" + teamName + "' created!"));
            return 1;
        } else {
            context.getSource().sendFailure(Component.literal("§c[KAOS] Team already exists!"));
            return 0;
        }
    }

    /**
     * Delete a team
     */
    private static int deleteTeam(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        if (team == null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        if (!team.isCaptain(player.getUUID())) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] Only the team owner can delete the team!"));
            return 0;
        }

        TeamManager.getInstance().deleteTeam(team.getName());
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] Team deleted!"));
        return 1;
    }

    /**
     * Leave the current team
     */
    private static int leaveTeam(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        if (team == null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        if (team.isCaptain(player.getUUID())) {
            context.getSource()
                    .sendFailure(Component.literal("§c[KAOS] Team owners cannot leave! Delete the team instead."));
            return 0;
        }

        TeamManager.getInstance().removePlayerFromTeam(player.getUUID());
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] You left the team!"));
        return 1;
    }

    /**
     * Show team information
     */
    private static int teamInfo(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        if (team == null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        context.getSource().sendSystemMessage(
                Component.literal("§6§l[Team Info]§r\n" +
                        "§eName: §f" + team.getName() + "\n" +
                        "§eMembers: §f" + team.getMemberCount()));
        return 1;
    }

    /**
     * List all teams
     */
    private static int listTeams(CommandContext<CommandSourceStack> context) {
        Collection<Team> teams = TeamManager.getInstance().getAllTeams();

        if (teams.isEmpty()) {
            context.getSource().sendSystemMessage(Component.literal("§e[KAOS] No teams exist!"));
            return 1;
        }

        StringBuilder message = new StringBuilder("§6§l[Teams]§r\n");
        for (Team team : teams) {
            message.append("§e").append(team.getName())
                    .append("§r - §f").append(team.getMemberCount())
                    .append(" members\n");
        }

        context.getSource().sendSystemMessage(Component.literal(message.toString()));
        return 1;
    }

    /**
     * Show the current timer
     */
    private static int showTimer(CommandContext<CommandSourceStack> context) {
        GameTimer timer = TimerManager.getInstance().getMainTimer();
        String status = timer.isRunning() ? "§aRunning" : "§cStopped";

        context.getSource().sendSystemMessage(
                Component.literal("§6§l[Timer]§r\n" +
                        "§eStatus: " + status + "\n" +
                        "§eTime: §f" + timer.getFormattedTime()));
        return 1;
    }

    /**
     * Show locked dimensions
     */
    private static int showDimensions(CommandContext<CommandSourceStack> context) {
        java.util.List<DimensionLock> locks = DimensionLockManager.getInstance().getAllLocks();

        if (locks.isEmpty()) {
            context.getSource().sendSystemMessage(
                    Component.literal("§a[KAOS] No dimensions are currently locked!"));
            return 1;
        }

        context.getSource().sendSystemMessage(Component.literal("§6§l[Locked Dimensions]§r"));
        for (DimensionLock lock : locks) {
            String displayName = DimensionLockManager.getInstance().getDimensionDisplayName(lock.getDimensionKey());
            String remaining = DimensionLockManager.getInstance().getFormattedRemainingTime(lock.getDimensionKey());
            context.getSource().sendSystemMessage(
                    Component.literal("§c" + displayName + "§r - §e" + remaining + " remaining"));
        }
        return 1;
    }

    /**
     * Set team icon URL
     */
    private static int setTeamIcon(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String rawUrl = StringArgumentType.getString(context, "url");

        // Sanitize input: remove surrounding quotes if present (common when copying
        // paths in Windows)
        String url = rawUrl.replace("\"", "");

        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        if (team == null) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        if (!team.isCaptain(player.getUUID())) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] Only the team captain can change the icon!"));
            return 0;
        }

        // Validate input
        boolean isWeb = url.startsWith("http://") || url.startsWith("https://");
        if (!isWeb) {
            // Assume local file
            java.io.File file = new java.io.File(url);
            if (!file.exists() || !file.isFile()) {
                context.getSource().sendSystemMessage(
                        Component.literal("§c[KAOS] Error: File not found!"));
                context.getSource().sendSystemMessage(
                        Component.literal("§7Path: " + url));
                return 0;
            }
        }

        team.setIconUrl(url);
        TeamManager.getInstance().saveTeamData();
        TeamManager.getInstance().broadcastUpdate(team.getName());

        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Team icon set!"));
        if (isWeb) {
            context.getSource().sendSystemMessage(Component.literal("§7URL: " + url));
        } else {
            context.getSource().sendSystemMessage(Component.literal("§7Local File: " + url));
        }
        return 1;
    }

    /**
     * Set team color
     */
    private static int setTeamColor(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String hexColor = StringArgumentType.getString(context, "hexColor");

        // Validate hex color format
        if (!hexColor.matches("^#[0-9A-Fa-f]{6}$")) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] Invalid color format! Use hex format like #FF5733"));
            return 0;
        }

        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        if (team == null) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        if (!team.isCaptain(player.getUUID())) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] Only the team captain can change the color!"));
            return 0;
        }

        team.setTeamColor(hexColor);
        TeamManager.getInstance().saveTeamData();
        TeamManager.getInstance().broadcastUpdate(team.getName());

        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Team color set to " + hexColor));
        return 1;
    }

    /**
     * Set background removal for team icon
     */
    private static int setRemoveBackground(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String enabledStr = StringArgumentType.getString(context, "enabled");

        boolean enabled = enabledStr.equalsIgnoreCase("true") || enabledStr.equalsIgnoreCase("yes")
                || enabledStr.equalsIgnoreCase("on");

        Team team = TeamManager.getInstance().getPlayerTeam(player.getUUID());
        if (team == null) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        if (!team.isCaptain(player.getUUID())) {
            context.getSource().sendSystemMessage(
                    Component.literal("§c[KAOS] Only the team captain can change this setting!"));
            return 0;
        }

        team.setRemoveBackground(enabled);
        TeamManager.getInstance().saveTeamData();
        TeamManager.getInstance().broadcastUpdate(team.getName());

        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Background removal " + (enabled ? "enabled" : "disabled")));
        return 1;
    }

    private static int invitePlayer(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer inviter = context.getSource().getPlayerOrException();
        ServerPlayer invited = EntityArgument.getPlayer(context, "player");

        if (inviter.getUUID().equals(invited.getUUID())) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You cannot invite yourself!"));
            return 0;
        }

        Team team = TeamManager.getInstance().getPlayerTeam(inviter.getUUID());
        if (team == null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You are not in a team!"));
            return 0;
        }

        if (!team.isCaptain(inviter.getUUID())) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] Only the team captain can invite players!"));
            return 0;
        }

        // Check if invited player is already in a team
        if (TeamManager.getInstance().getPlayerTeam(invited.getUUID()) != null) {
            context.getSource().sendFailure(
                    Component.literal("§c[KAOS] " + invited.getName().getString() + " is already in a team!"));
            return 0;
        }

        // Send invite
        com.kaos.team.TeamInviteManager.getInstance().createInvite(inviter, invited, team.getName());
        return 1;
    }

    private static int acceptInvite(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        com.kaos.team.TeamInvite invite = com.kaos.team.TeamInviteManager.getInstance().getInvite(player.getUUID());

        if (invite == null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You have no pending invites."));
            return 0;
        }

        if (TeamManager.getInstance().getPlayerTeam(player.getUUID()) != null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You are already in a team! Leave it first."));
            return 0;
        }

        // Join team
        if (TeamManager.getInstance().addPlayerToTeam(player.getUUID(), invite.getTeamName())) {
            context.getSource()
                    .sendSystemMessage(Component.literal("§a[KAOS] Joined team " + invite.getTeamName() + "!"));

            // Notify inviter
            ServerPlayer inviter = player.server.getPlayerList().getPlayer(invite.getInviterId());
            if (inviter != null) {
                inviter.sendSystemMessage(
                        Component.literal("§a[KAOS] " + player.getName().getString() + " accepted your invite!"));
            }

            com.kaos.team.TeamInviteManager.getInstance().removeInvite(player.getUUID());
            return 1;
        } else {
            context.getSource()
                    .sendFailure(Component.literal("§c[KAOS] Failed to join team (maybe it no longer exists?)"));
            return 0;
        }
    }

    private static int declineInvite(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        com.kaos.team.TeamInvite invite = com.kaos.team.TeamInviteManager.getInstance().getInvite(player.getUUID());

        if (invite == null) {
            context.getSource().sendFailure(Component.literal("§c[KAOS] You have no pending invites."));
            return 0;
        }

        com.kaos.team.TeamInviteManager.getInstance().removeInvite(player.getUUID());
        context.getSource().sendSystemMessage(Component.literal("§e[KAOS] Invite declined."));

        // Notify inviter
        ServerPlayer inviter = player.server.getPlayerList().getPlayer(invite.getInviterId());
        if (inviter != null) {
            inviter.sendSystemMessage(
                    Component.literal("§c[KAOS] " + player.getName().getString() + " declined your invite."));
        }
        return 1;
    }
}
