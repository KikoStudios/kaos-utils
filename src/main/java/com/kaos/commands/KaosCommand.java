package com.kaos.commands;

import com.kaos.dimension.DimensionLock;
import com.kaos.dimension.DimensionLockManager;
import com.kaos.timer.TimerManager;
import com.kaos.util.PermissionHelper;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;

public class KaosCommand {

    /**
     * Register the /kaos command
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("kaos")
                .requires(source -> PermissionHelper.hasKaosCommandPermission(source))
                .then(Commands.literal("gamestart")
                        .executes(KaosCommand::gameStart))
                .then(Commands.literal("gamerestart")
                        .executes(KaosCommand::gameRestart))
                .then(Commands.literal("gamepause")
                        .executes(KaosCommand::gamePause))
                .then(Commands.literal("gameresume")
                        .executes(KaosCommand::gameResume))
                .then(Commands.literal("dimension")
                        .then(Commands.literal("lock")
                                .then(Commands.argument("dimension", StringArgumentType.string())
                                        .then(Commands.argument("time", StringArgumentType.greedyString())
                                                .executes(KaosCommand::lockDimension))))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("dimension", StringArgumentType.string())
                                        .executes(KaosCommand::unlockDimension)))
                        .then(Commands.literal("list")
                                .executes(KaosCommand::listDimensions))
                        .then(Commands.literal("clear")
                                .executes(KaosCommand::clearDimensions)))
                .then(Commands.literal("config")
                        .then(Commands.literal("export")
                                .executes(KaosCommand::exportConfig))
                        .then(Commands.literal("reload")
                                .executes(KaosCommand::reloadConfig))
                        .then(Commands.literal("setTrusted")
                                .then(Commands.argument("playerName", StringArgumentType.word())
                                        .executes(KaosCommand::setTrustedPlayer)))
                        .then(Commands.literal("clearTrusted")
                                .executes(KaosCommand::clearTrustedPlayer)))
                .then(Commands.literal("circle")
                        .requires(source -> PermissionHelper.hasKaosCommandPermission(source))
                        .then(Commands.literal("set")
                                .then(Commands
                                        .argument("radius",
                                                com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                        .executes(KaosCommand::setCircle)))
                        .then(Commands.literal("preview")
                                .executes(KaosCommand::previewCircle))
                        .then(Commands.literal("assemble")
                                .executes(KaosCommand::assembleCircle))
                        .then(Commands.literal("clear")
                                .executes(KaosCommand::clearCirclePreview))
                        .then(Commands.literal("start")
                                .then(Commands
                                        .argument("seconds",
                                                com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                        .executes(KaosCommand::startCircleSequence))))
                .then(Commands.literal("lobby")
                        .requires(source -> PermissionHelper.hasKaosCommandPermission(source))
                        .then(Commands.literal("on")
                                .executes(KaosCommand::createLobby))
                        .then(Commands.literal("off")
                                .executes(KaosCommand::removeLobby)))
                .executes(KaosCommand::showHelp));
    }

    private static int setCircle(CommandContext<CommandSourceStack> context) {
        net.minecraft.server.level.ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        int radius = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "radius");
        net.minecraft.core.BlockPos pos = player.blockPosition();

        com.kaos.circle.SpawnCircleManager.getInstance().setCircle(player.serverLevel(), pos, radius);

        context.getSource().sendSystemMessage(Component.literal(
                String.format("§a[KAOS] Circle center set at [%d, %d, %d] with radius %d",
                        pos.getX(), pos.getY(), pos.getZ(), radius)));
        return 1;
    }

    private static int previewCircle(CommandContext<CommandSourceStack> context) {
        int playerCount = context.getSource().getServer().getPlayerCount();
        if (playerCount == 0)
            playerCount = 5; // Default for empty server testing

        com.kaos.circle.SpawnCircleManager.getInstance().showPreview(playerCount);
        context.getSource()
                .sendSystemMessage(Component.literal("§a[KAOS] Showing preview for " + playerCount + " players"));
        return 1;
    }

    private static int assembleCircle(CommandContext<CommandSourceStack> context) {
        com.kaos.circle.SpawnCircleManager.getInstance().assemblePlayers();
        return 1;
    }

    private static int clearCirclePreview(CommandContext<CommandSourceStack> context) {
        com.kaos.circle.SpawnCircleManager.getInstance().clearPreview();
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] Preview cleared"));
        return 1;
    }

    private static int startCircleSequence(CommandContext<CommandSourceStack> context) {
        int seconds = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "seconds");
        com.kaos.circle.SpawnCircleManager.getInstance().startSequence(seconds);
        return 1;
    }

    private static int createLobby(CommandContext<CommandSourceStack> context) {
        net.minecraft.server.level.ServerPlayer player = context.getSource().getPlayer();
        if (player == null)
            return 0;

        com.kaos.lobby.LobbyManager.getInstance().createLobby(player.serverLevel(), player.blockPosition());
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] Lobby created and players teleported!"));
        return 1;
    }

    private static int removeLobby(CommandContext<CommandSourceStack> context) {
        com.kaos.lobby.LobbyManager.getInstance().removeLobby();
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] Lobby removed."));
        return 1;
    }

    /**
     * Show help message
     */
    private static int showHelp(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSystemMessage(
                Component.literal("§6§l[KAOS Utilities]§r\n" +
                        "§e/kaos gamestart§r - Start the game timer\n" +
                        "§e/kaos gamerestart§r - Reset the game timer to 0 (doesn't start)\n" +
                        "§e/kaos gamepause§r - Pause the game timer\n" +
                        "§e/kaos gameresume§r - Resume the game timer\n" +
                        "§e/kaos dimension lock <dimension> <time>§r - Lock a dimension\n" +
                        "  §7Examples: nether, end, overworld, or minecraft:the_nether\n" +
                        "  §7Time: 10s, 5m, 2h, 1d (or combine: 1d 5h 30m)\n" +
                        "§e/kaos dimension unlock <dimension>§r - Unlock a dimension\n" +
                        "§e/kaos dimension list§r - List all dimension locks\n" +
                        "§e/kaos dimension clear§r - Clear all dimension locks\n" +
                        "§e/kaos config export§r - Export config to file\n" +
                        "§e/kaos config reload§r - Reload config from file\n" +
                        "§e/kaos config setTrusted <playerName>§r - Set trusted player (saves to config)\n" +
                        "§e/kaos config clearTrusted§r - Clear trusted player (saves to config)"));
        return 1;
    }

    /**
     * Start the game timer
     */
    private static int gameStart(CommandContext<CommandSourceStack> context) {
        TimerManager.getInstance().startTimer();
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] Game timer started!"));
        return 1;
    }

    /**
     * Restart the game timer (reset to 0 but don't start)
     */
    private static int gameRestart(CommandContext<CommandSourceStack> context) {
        TimerManager.getInstance().resetTimer();
        context.getSource()
                .sendSystemMessage(Component.literal("§a[KAOS] Game timer reset! Use /kaos gamestart to begin."));
        return 1;
    }

    /**
     * Pause the game timer
     */
    private static int gamePause(CommandContext<CommandSourceStack> context) {
        TimerManager.getInstance().pauseTimer();
        context.getSource().sendSystemMessage(Component.literal("§e[KAOS] Game timer paused!"));
        return 1;
    }

    /**
     * Resume the game timer
     */
    private static int gameResume(CommandContext<CommandSourceStack> context) {
        TimerManager.getInstance().resumeTimer();
        context.getSource().sendSystemMessage(Component.literal("§a[KAOS] Game timer resumed!"));
        return 1;
    }

    /**
     * Lock a dimension
     */
    private static int lockDimension(CommandContext<CommandSourceStack> context) {
        String dimension = StringArgumentType.getString(context, "dimension");
        String timeString = StringArgumentType.getString(context, "time");

        if (DimensionLockManager.getInstance().lockDimension(dimension, timeString)) {
            String displayName = DimensionLockManager.getInstance().getDimensionDisplayName(dimension);
            context.getSource().sendSystemMessage(
                    Component.literal("§a[KAOS] " + displayName + " locked for " + timeString));
            return 1;
        } else {
            context.getSource().sendFailure(
                    Component.literal("§c[KAOS] Invalid time format! Use format like: 10d 5h 20m 30s"));
            return 0;
        }
    }

    /**
     * Unlock a dimension
     */
    private static int unlockDimension(CommandContext<CommandSourceStack> context) {
        String dimension = StringArgumentType.getString(context, "dimension");

        if (DimensionLockManager.getInstance().unlockDimension(dimension)) {
            String displayName = DimensionLockManager.getInstance().getDimensionDisplayName(dimension);
            context.getSource().sendSystemMessage(
                    Component.literal("§a[KAOS] " + displayName + " unlocked!"));
            return 1;
        } else {
            context.getSource().sendFailure(
                    Component.literal("§c[KAOS] Dimension is not locked!"));
            return 0;
        }
    }

    /**
     * List all dimension locks
     */
    private static int listDimensions(CommandContext<CommandSourceStack> context) {
        List<DimensionLock> locks = DimensionLockManager.getInstance().getAllLocks();

        if (locks.isEmpty()) {
            context.getSource().sendSystemMessage(
                    Component.literal("§e[KAOS] No dimensions are currently locked."));
            return 1;
        }

        context.getSource().sendSystemMessage(Component.literal("§6§l[Locked Dimensions]§r"));
        for (DimensionLock lock : locks) {
            String displayName = DimensionLockManager.getInstance().getDimensionDisplayName(lock.getDimensionKey());
            String remaining = DimensionLockManager.getInstance().getFormattedRemainingTime(lock.getDimensionKey());
            context.getSource().sendSystemMessage(
                    Component.literal("§e" + displayName + "§r - §f" + remaining + " remaining"));
        }
        return 1;
    }

    /**
     * Clear all dimension locks
     */
    private static int clearDimensions(CommandContext<CommandSourceStack> context) {
        DimensionLockManager.getInstance().clearAllLocks();
        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] All dimension locks cleared!"));
        return 1;
    }

    /**
     * Export config to file
     */
    private static int exportConfig(CommandContext<CommandSourceStack> context) {
        com.kaos.config.ConfigManager.getInstance().saveConfig();
        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Configuration exported to config/kaos-config.json"));
        return 1;
    }

    /**
     * Reload config from file
     */
    private static int reloadConfig(CommandContext<CommandSourceStack> context) {
        com.kaos.config.ConfigManager.getInstance().loadConfig();
        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Configuration reloaded from file!"));
        return 1;
    }

    /**
     * Set the trusted player name (saves to config)
     */
    private static int setTrustedPlayer(CommandContext<CommandSourceStack> context) {
        String playerName = StringArgumentType.getString(context, "playerName");
        com.kaos.config.ConfigManager.getInstance().getConfig().setTrustedPlayerName(playerName);
        com.kaos.config.ConfigManager.getInstance().saveConfig();
        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Trusted player set to: §e" + playerName + "§a (saved to config)"));
        return 1;
    }

    /**
     * Clear the trusted player name (saves to config)
     */
    private static int clearTrustedPlayer(CommandContext<CommandSourceStack> context) {
        com.kaos.config.ConfigManager.getInstance().getConfig().setTrustedPlayerName("");
        com.kaos.config.ConfigManager.getInstance().saveConfig();
        context.getSource().sendSystemMessage(
                Component.literal("§a[KAOS] Trusted player cleared (saved to config)"));
        return 1;
    }
}
