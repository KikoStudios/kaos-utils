package com.kaos.events;

import com.kaos.dimension.DimensionLockManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PortalBlockHandler {
    
    // Cooldown map to prevent spam messages
    private static final Map<UUID, Long> messageCooldowns = new HashMap<>();
    private static final long MESSAGE_COOLDOWN_MS = 3000; // 3 seconds
    
    /**
     * Register the portal block event handler
     */
    public static void register() {
        // Prevent portal ignition with flint and steel on obsidian
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }
            
            BlockPos pos = hitResult.getBlockPos();
            
            // Check if player is using flint and steel on obsidian
            if (serverPlayer.getItemInHand(hand).getItem() instanceof FlintAndSteelItem &&
                world.getBlockState(pos).is(Blocks.OBSIDIAN)) {
                
                // Check if Nether is locked
                if (DimensionLockManager.getInstance().isDimensionLocked("minecraft:the_nether")) {
                    // Send message with cooldown
                    if (canSendMessage(serverPlayer.getUUID())) {
                        String remainingTime = DimensionLockManager.getInstance()
                            .getFormattedRemainingTime("minecraft:the_nether");
                        serverPlayer.sendSystemMessage(
                            Component.literal("§c[KAOS] The Nether is currently locked!"));
                        serverPlayer.sendSystemMessage(
                            Component.literal("§e[KAOS] Time remaining: " + remainingTime));
                    }
                    return InteractionResult.FAIL;
                }
            }
            
            return InteractionResult.PASS;
        });
    }
    
    /**
     * Check if the dimension change should be blocked
     * Called from the mixin
     */
    public static boolean checkPortalEntry(ServerPlayer player, net.minecraft.server.level.ServerLevel targetLevel) {
        String targetDimension = targetLevel.dimension().location().toString();
        
        // Check if target dimension is locked
        if (DimensionLockManager.getInstance().isDimensionLocked(targetDimension)) {
            String dimensionName = DimensionLockManager.getInstance().getDimensionDisplayName(targetDimension);
            String remainingTime = DimensionLockManager.getInstance().getFormattedRemainingTime(targetDimension);
            
            // Send message with cooldown
            if (canSendMessage(player.getUUID())) {
                player.sendSystemMessage(Component.literal("§c[KAOS] " + dimensionName + " is currently locked!"));
                player.sendSystemMessage(Component.literal("§e[KAOS] Time remaining: " + remainingTime));
            }
            
            return false; // Block the teleport
        }
        
        return true; // Allow the teleport
    }
    
    /**
     * Check if we can send a message to the player (cooldown check)
     */
    private static boolean canSendMessage(UUID playerUUID) {
        long currentTime = System.currentTimeMillis();
        Long lastMessageTime = messageCooldowns.get(playerUUID);
        
        if (lastMessageTime == null || (currentTime - lastMessageTime) > MESSAGE_COOLDOWN_MS) {
            messageCooldowns.put(playerUUID, currentTime);
            return true;
        }
        
        return false;
    }
    
    /**
     * Clean up old cooldown entries
     */
    public static void cleanupCooldowns() {
        long currentTime = System.currentTimeMillis();
        messageCooldowns.entrySet().removeIf(entry -> 
            (currentTime - entry.getValue()) > MESSAGE_COOLDOWN_MS * 2);
    }
}
