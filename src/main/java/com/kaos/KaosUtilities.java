package com.kaos;

import com.kaos.commands.KaosCommand;
import com.kaos.commands.PlayerCommand;
import com.kaos.config.ConfigManager;
import com.kaos.dimension.DimensionLockManager;
import com.kaos.events.PortalBlockHandler;
import com.kaos.team.TeamManager;
import com.kaos.timer.TimerManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KaosUtilities implements ModInitializer {
	public static final String MOD_ID = "kaos-utilities";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("KAOS Utilities initialized! Ready to help manage your SMP server.");

		// Register commands
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			KaosCommand.register(dispatcher);
			PlayerCommand.register(dispatcher);
			LOGGER.info("Commands registered");
		});

		// Register portal blocking handler
		PortalBlockHandler.register();

		// Register dimension unlock checker
		com.kaos.dimension.DimensionUnlockChecker.register();

		// Register networking
		com.kaos.network.KaosPacketHandler.register();

		// Register lobby protection
		com.kaos.events.LobbyProtectionHandler.register();

		// Register server lifecycle events
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			LOGGER.info("Server starting - initializing KAOS systems...");

			// Initialize config manager with server directory
			java.io.File configDir = new java.io.File("config");
			if (!configDir.exists()) {
				configDir.mkdirs();
			}
			ConfigManager.getInstance().initialize(configDir);

			// Initialize timer manager
			TimerManager.getInstance().initialize(server);

			// Initialize team manager
			TeamManager.getInstance().initialize(server);

			// Initialize dimension lock manager
			DimensionLockManager.getInstance().initialize(server);

			// Initialize circle manager
			com.kaos.circle.SpawnCircleManager.getInstance().init(server);

			LOGGER.info("KAOS systems initialized");
		});

		// Register join event to sync teams and schedule lobby teleportation
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();

			// Sync all teams to the joining player
			for (com.kaos.team.Team team : com.kaos.team.TeamManager.getInstance().getAllTeams()) {
				com.kaos.network.KaosPacketHandler.sendTeamUpdate(player, team);
			}

			// Schedule teleport to lobby next tick if lobby is active (safer on join)
			if (com.kaos.lobby.LobbyManager.getInstance().isLobbyActive()) {
				com.kaos.lobby.LobbyManager.getInstance().queueTeleportToLobby(player);
			}
		});

		// Register tick event
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			com.kaos.timer.TimerManager.getInstance().onServerTick(server);
			com.kaos.circle.SpawnCircleManager.getInstance().tick();
			com.kaos.lobby.LobbyManager.getInstance().tick();
		});

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			LOGGER.info("Server stopping - saving KAOS data...");

			// Save all data
			TimerManager.getInstance().saveTimerData();
			TeamManager.getInstance().saveTeamData();
			DimensionLockManager.getInstance().saveLockData();
			ConfigManager.getInstance().saveConfig();

			LOGGER.info("KAOS data saved");
		});
	}
}
