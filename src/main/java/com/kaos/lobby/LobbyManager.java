package com.kaos.lobby;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

public class LobbyManager {
    private static LobbyManager instance;
    private ServerLevel level;
    private BlockPos lobbyCenter;
    private boolean isLobbyActive = false;
    private Set<BlockPos> placedBlocks = new HashSet<>();
    private java.util.Queue<java.util.UUID> pendingTeleports = new java.util.ArrayDeque<>();

    private LobbyManager() {
    }

    public static LobbyManager getInstance() {
        if (instance == null) {
            instance = new LobbyManager();
        }
        return instance;
    }

    public void createLobby(ServerLevel level, BlockPos center) {
        if (isLobbyActive)
            removeLobby();

        this.level = level;
        // Build high up, but check limit.
        // User requested "a little bit lower so it can see the ground".
        // Instead of 300 (almost limit), let's do center + 100.
        int y = Math.min(center.getY() + 100, level.getMaxBuildHeight() - 20);
        this.lobbyCenter = new BlockPos(center.getX(), y, center.getZ());
        this.isLobbyActive = true;
        this.placedBlocks.clear();

        buildPlatform();

        teleportPlayers();
    }

    private void buildPlatform() {
        String path = com.kaos.config.ConfigManager.getInstance().getConfig().getLobby().getStructurePath();
        if (placeStructure(path)) {
            return;
        }

        // Fallback to default glass platform
        BlockState glass = Blocks.GLASS.defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();

        int radius = 10;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = lobbyCenter.offset(x, 0, z);

                // Barrier layer (bottom)
                level.setBlockAndUpdate(pos.below(), barrier);
                placedBlocks.add(pos.below());

                // Glass layer (top)
                level.setBlockAndUpdate(pos, glass);
                placedBlocks.add(pos);

                // Walls (Barriers)
                if (x == -radius || x == radius || z == -radius || z == radius) {
                    for (int h = 1; h <= 3; h++) {
                        level.setBlockAndUpdate(pos.above(h), barrier);
                        placedBlocks.add(pos.above(h));
                    }
                }
            }
        }
    }

    private boolean placeStructure(String path) {
        com.kaos.KaosUtilities.LOGGER.info("Attempting to load structure from path: " + path);
        try {
            net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template = null;

            // Try loading as ResourceLocation first
            if (!path.contains("/") && !path.contains("\\") && path.contains(":")) {
                net.minecraft.resources.ResourceLocation loc = net.minecraft.resources.ResourceLocation.parse(path);
                com.kaos.KaosUtilities.LOGGER.info("Trying to load as ResourceLocation: " + loc);
                var optional = level.getStructureManager().get(loc);
                if (optional.isPresent()) {
                    template = optional.get();
                    com.kaos.KaosUtilities.LOGGER.info("Structure found in StructureManager!");
                } else {
                    com.kaos.KaosUtilities.LOGGER.warn("Structure NOT found in StructureManager: " + loc);
                }
            }

            // Try loading from file
            if (template == null) {
                java.io.File file = new java.io.File(path);
                com.kaos.KaosUtilities.LOGGER.info("Trying to load from file: " + file.getAbsolutePath());
                if (file.exists()) {
                    java.io.FileInputStream fis = new java.io.FileInputStream(file);
                    net.minecraft.nbt.CompoundTag nbt = net.minecraft.nbt.NbtIo.readCompressed(fis,
                            net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                    fis.close();
                    template = level.getStructureManager().readStructure(nbt);
                    com.kaos.KaosUtilities.LOGGER.info("Structure loaded from file successfully.");
                } else {
                    com.kaos.KaosUtilities.LOGGER.warn("File does not exist: " + file.getAbsolutePath());
                }
            }

            if (template == null) {
                com.kaos.KaosUtilities.LOGGER.error("Failed to load structure: Template is null.");
                return false;
            }

            net.minecraft.core.Vec3i size = template.getSize();
            BlockPos offset = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
            BlockPos placePos = lobbyCenter.offset(-offset.getX(), 0, -offset.getZ());

            net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();

            // Place it
            template.placeInWorld(level, placePos, placePos, settings, net.minecraft.util.RandomSource.create(), 2);
            com.kaos.KaosUtilities.LOGGER.info("Structure placed at: " + placePos);

            // Track blocks for removal
            for (int x = 0; x < size.getX(); x++) {
                for (int y = 0; y < size.getY(); y++) {
                    for (int z = 0; z < size.getZ(); z++) {
                        placedBlocks.add(placePos.offset(x, y, z));
                    }
                }
            }

            // Scan for Red Concrete
            boolean foundSpawn = false;
            for (int x = 0; x < size.getX(); x++) {
                for (int y = 0; y < size.getY(); y++) {
                    for (int z = 0; z < size.getZ(); z++) {
                        BlockPos p = placePos.offset(x, y, z);
                        if (level.getBlockState(p).is(Blocks.RED_CONCRETE)) {
                            this.lobbyCenter = p;
                            foundSpawn = true;
                            com.kaos.KaosUtilities.LOGGER.info("Found Red Concrete spawn point at: " + p);
                        }
                    }
                }
            }
            if (!foundSpawn) {
                com.kaos.KaosUtilities.LOGGER.warn("No Red Concrete found in structure, using default center.");
            }

            return true;
        } catch (Exception e) {
            com.kaos.KaosUtilities.LOGGER.error("Failed to load lobby structure with exception", e);
            return false;
        }
    }

    public void teleportPlayers() {
        if (!isLobbyActive || level == null)
            return;

        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            // User requested spawn to be one block higher (y+2) to avoid getting stuck
            player.teleportTo(level, lobbyCenter.getX() + 0.5, lobbyCenter.getY() + 2, lobbyCenter.getZ() + 0.5, 0, 0);
            ensureRespawnAtLobby(player);
        }
    }

    public void removeLobby() {
        if (!isLobbyActive || level == null)
            return;

        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : placedBlocks) {
            level.setBlockAndUpdate(pos, air);
        }

        placedBlocks.clear();
        isLobbyActive = false;
    }

    public boolean isBlockProtected(BlockPos pos) {
        if (!isLobbyActive)
            return false;
        return placedBlocks.contains(pos);
    }

    /**
     * Check if lobby is currently active
     */
    public boolean isLobbyActive() {
        return isLobbyActive;
    }

    /**
     * Teleport a single player to the lobby
     * Used when a player joins while lobby is active
     */
    public void teleportPlayerToLobby(ServerPlayer player) {
        if (!isLobbyActive || level == null)
            return;

        // User requested spawn to be one block higher (y+2) to avoid getting stuck
        player.teleportTo(level, lobbyCenter.getX() + 0.5, lobbyCenter.getY() + 2, lobbyCenter.getZ() + 0.5, 0, 0);
        ensureRespawnAtLobby(player);
    }

    /**
     * Queue teleport to lobby to be processed next tick.
     */
    public void queueTeleportToLobby(ServerPlayer player) {
        if (!isLobbyActive || level == null || player == null)
            return;
        pendingTeleports.add(player.getUUID());
    }

    /**
     * Tick lobby manager to process queued teleports.
     */
    public void tick() {
        if (!isLobbyActive || level == null)
            return;
        while (!pendingTeleports.isEmpty()) {
            java.util.UUID uuid = pendingTeleports.poll();
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            if (player != null) {
                player.teleportTo(level, lobbyCenter.getX() + 0.5, lobbyCenter.getY() + 2, lobbyCenter.getZ() + 0.5, 0,
                        0);
                ensureRespawnAtLobby(player);
            }
        }
    }

    private void ensureRespawnAtLobby(ServerPlayer player) {
        try {
            player.setRespawnPosition(level.dimension(), lobbyCenter, 0.0F, true, false);
        } catch (Exception ignored) {
        }
    }
}
