package com.kaos.circle;

import com.kaos.KaosUtilities;
import com.kaos.timer.TimerManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SpawnCircleManager {
    private static SpawnCircleManager instance;
    private MinecraftServer server;
    
    // Circle configuration
    private BlockPos center;
    private double radius = 10.0;
    private ServerLevel level; // Dimension for the circle
    
    // State
    private List<UUID> previewEntityUuids = new ArrayList<>();
    private boolean isStarting = false;
    private int countdownSeconds = 0;
    private int ticksSinceLastSecond = 0;
    
    // Frozen players mapping to their freeze position
    private Map<UUID, Vec3> frozenPlayers = new HashMap<>();

    private SpawnCircleManager() {}

    public static SpawnCircleManager getInstance() {
        if (instance == null) {
            instance = new SpawnCircleManager();
        }
        return instance;
    }

    public void init(MinecraftServer server) {
        this.server = server;
    }

    /**
     * Set the circle center and radius
     */
    public void setCircle(ServerLevel level, BlockPos center, double radius) {
        this.level = level;
        this.center = center;
        this.radius = radius;
        clearPreview(); // Clear old preview if exists
    }
    
    public String getStatus() {
        if (center == null) return "Not set";
        return String.format("Center: [%d, %d, %d], Radius: %.1f, Dim: %s", 
            center.getX(), center.getY(), center.getZ(), radius, level.dimension().location());
    }

    /**
     * Show preview with armor stands
     */
    public void showPreview(int playerCount) {
        if (center == null || level == null) return;
        
        clearPreview();
        
        // Dynamic Radius Logic (Match startSequence)
        if (playerCount > 0) {
            this.radius = Math.max(5.0, (playerCount / 2.0) + 2.0);
        }
        
        List<Vec3> positions = calculatePositions(playerCount);
        for (Vec3 pos : positions) {
            ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
            stand.setPos(pos.x, pos.y, pos.z);
            stand.setNoGravity(true);
            stand.setCustomName(Component.literal("Player Preview"));
            stand.setCustomNameVisible(true);
            stand.setShowArms(true);
            
            level.addFreshEntity(stand);
            previewEntityUuids.add(stand.getUUID());
        }
    }
    
    /**
     * Clear preview entities
     */
    public void clearPreview() {
        if (level == null) return;
        
        for (UUID uuid : previewEntityUuids) {
            Entity entity = level.getEntity(uuid);
            if (entity != null) {
                entity.remove(Entity.RemovalReason.DISCARDED);
            }
        }
        previewEntityUuids.clear();
    }

    /**
     * Calculate positions on the circle
     */
    private List<Vec3> calculatePositions(int count) {
        List<Vec3> positions = new ArrayList<>();
        if (count == 0) return positions;
        
        double angleStep = 360.0 / count;
        
        for (int i = 0; i < count; i++) {
            double angle = Math.toRadians(i * angleStep);
            double x = center.getX() + 0.5 + (radius * Math.cos(angle));
            double z = center.getZ() + 0.5 + (radius * Math.sin(angle));
            double y = center.getY(); // Could adjust for ground height if needed
            
            positions.add(new Vec3(x, y, z));
        }
        return positions;
    }

    /**
     * Start the countdown sequence
     */
    // Attribute Helper Constants
    private static final net.minecraft.resources.ResourceLocation FREEZE_SPEED_ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("kaos", "freeze_speed");
    private static final net.minecraft.resources.ResourceLocation FREEZE_JUMP_ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("kaos", "freeze_jump");

    /**
     * Assemble players: Teleport and Freeze indefinitely
     */
    public void assemblePlayers() {
        if (level == null) return;
        
        clearPreview();
        
        // 1. Get players
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        
        // 2. Dynamic Radius Logic
        this.radius = Math.max(5.0, (players.size() / 2.0) + 2.0);
        
        List<Vec3> positions = calculatePositions(players.size());
        
        // 3. Teleport, Freeze, and Place Bases
        frozenPlayers.clear();
        net.minecraft.world.level.block.state.BlockState redConcrete = net.minecraft.world.level.block.Blocks.RED_CONCRETE.defaultBlockState();
        
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            Vec3 pos = positions.get(i);
            BlockPos blockPos = new BlockPos((int)pos.x, (int)pos.y, (int)pos.z);
            
            // Place Red Concrete Base (Persistent)
            level.setBlockAndUpdate(blockPos.below(), redConcrete);
            
            // Teleport
            player.teleportTo(level, pos.x, pos.y, pos.z, 0, 0); 
            
            // Face center
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new Vec3(center.getX() + 0.5, center.getY() + 1.6, center.getZ() + 0.5));
            
            // Freeze using Attributes (No FOV Zoom)
            net.minecraft.world.entity.ai.attributes.AttributeInstance speedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speedAttr != null && speedAttr.getModifier(FREEZE_SPEED_ID) == null) {
                speedAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(FREEZE_SPEED_ID, -1.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            
            net.minecraft.world.entity.ai.attributes.AttributeInstance jumpAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH);
            if (jumpAttr != null && jumpAttr.getModifier(FREEZE_JUMP_ID) == null) {
                jumpAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(FREEZE_JUMP_ID, -1.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            
            frozenPlayers.put(player.getUUID(), pos);
        }
        
        broadcast("§a§lPlayers Assembled! Ready to start.");
    }

    /**
     * Start the countdown sequence (Animation + Timer)
     */
    public void startSequence(int seconds) {
        if (level == null || center == null) return;
        if (isStarting) return; // Already running
        
        this.isStarting = true;
        this.countdownSeconds = seconds;
        this.ticksSinceLastSecond = 0;
        
        // Initial pillar state
        updatePillar(seconds); 
        
        broadcast("§a§lStarting in " + seconds + " seconds!");
    }
    
    public void tick() {
        if (!isStarting) return;
        
        // Ensure players stay frozen (Positional correction in case of client desync or pushes)
        for (Map.Entry<UUID, Vec3> entry : frozenPlayers.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                if (player.position().distanceToSqr(entry.getValue()) > 0.5) {
                    player.teleportTo(entry.getValue().x, entry.getValue().y, entry.getValue().z);
                }
            }
        }
        
        ticksSinceLastSecond++;
        if (ticksSinceLastSecond >= 20) {
            ticksSinceLastSecond = 0;
            countdownSeconds--;
            
            // Update Pillar Animation
            updatePillar(countdownSeconds);
            
            if (countdownSeconds > 0) {
                // Show countdown on screen (Title) for all players in range/frozen
                sendTitleToFrozenPlayers(ChatFormatting.YELLOW + "" + countdownSeconds);
                
                // Sound effect (optional but good)
                 for (UUID uuid : frozenPlayers.keySet()) {
                    ServerPlayer p = server.getPlayerList().getPlayer(uuid);
                    if (p != null) {
                        p.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.MASTER, 1.0f, 1.0f);
                    }
                 }
                 
                if (countdownSeconds <= 5) {
                    // Also broadcast chat for log? User said "remove from chat", so let's stick to Titles only.
                }
            } else {
                // START!
                finishSequence();
            }
        }
    }
    
    private void sendTitleToFrozenPlayers(String title) {
        net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket packet = new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(title));
        
        for (UUID uuid : frozenPlayers.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                player.connection.send(packet);
            }
        }
    }
    
    private void updatePillar(int secondsLeft) {
        if (level == null || center == null) return;
        
        net.minecraft.world.level.block.state.BlockState red = net.minecraft.world.level.block.Blocks.RED_WOOL.defaultBlockState();
        net.minecraft.world.level.block.state.BlockState yellow = net.minecraft.world.level.block.Blocks.YELLOW_WOOL.defaultBlockState();
        net.minecraft.world.level.block.state.BlockState green = net.minecraft.world.level.block.Blocks.LIME_WOOL.defaultBlockState();
        net.minecraft.world.level.block.state.BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

        if (secondsLeft > 3) {
             level.setBlockAndUpdate(center, air);
             level.setBlockAndUpdate(center.above(), air);
             level.setBlockAndUpdate(center.above(2), air);
        } else if (secondsLeft == 3) {
            level.setBlockAndUpdate(center, red);   
            level.setBlockAndUpdate(center.above(), air);
            level.setBlockAndUpdate(center.above(2), air);
        } else if (secondsLeft == 2) {
            level.setBlockAndUpdate(center, red);
            level.setBlockAndUpdate(center.above(), yellow);
            level.setBlockAndUpdate(center.above(2), air);
        } else if (secondsLeft == 1) {
            level.setBlockAndUpdate(center, red);
            level.setBlockAndUpdate(center.above(), yellow);
            level.setBlockAndUpdate(center.above(2), green);
        } else if (secondsLeft == 0) {
            // Should be removed in finishSequence
        }
    }

    private void removePillar() {
        if (level == null || center == null) return;
        net.minecraft.world.level.block.state.BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        level.setBlockAndUpdate(center, air);
        level.setBlockAndUpdate(center.above(), air);
        level.setBlockAndUpdate(center.above(2), air);
    }
    
    private void finishSequence() {
        isStarting = false;
        
        // unfreeze players (remove attributes)
        for (UUID uuid : frozenPlayers.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                net.minecraft.world.entity.ai.attributes.AttributeInstance speedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                if (speedAttr != null) {
                    speedAttr.removeModifier(FREEZE_SPEED_ID);
                }
                
                net.minecraft.world.entity.ai.attributes.AttributeInstance jumpAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH);
                if (jumpAttr != null) {
                    jumpAttr.removeModifier(FREEZE_JUMP_ID);
                }
            }
        }
        frozenPlayers.clear();
        removePillar();
        
        // Remove Lobby if active
        com.kaos.lobby.LobbyManager.getInstance().removeLobby();
        
        // Broadcast GO title
        sendTitleToFrozenPlayers(ChatFormatting.GREEN + "" + ChatFormatting.BOLD + "GO! GO! GO!");
        // Keep chat message as log? User said "put it on the screen". 
        // Let's keep chat for history, but main focus is screen.
        broadcast("§a§lGO! GO! GO!");
        
        // Start Global Timer
        TimerManager.getInstance().startTimer();
    }
    
    private void broadcast(String msg) {
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        }
    }
}
