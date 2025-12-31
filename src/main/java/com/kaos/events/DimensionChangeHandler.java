package com.kaos.events;

import com.kaos.dimension.DimensionLockManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class DimensionChangeHandler {
    
    /**
     * Register the dimension change event handler
     */
    public static void register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
            DimensionChangeHandler::onPlayerChangeDimension
        );
    }
    
    /**
     * Called when a player changes dimensions
     */
    private static void onPlayerChangeDimension(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
        String destinationKey = destination.dimension().location().toString();
        
        // Check if the destination dimension is locked
        if (DimensionLockManager.getInstance().isDimensionLocked(destinationKey)) {
            // Get remaining time
            String remainingTime = DimensionLockManager.getInstance().getFormattedRemainingTime(destinationKey);
            String dimensionName = DimensionLockManager.getInstance().getDimensionDisplayName(destinationKey);
            
            // Send message to player
            player.sendSystemMessage(Component.literal("§c[KAOS] " + dimensionName + " is currently locked!"));
            player.sendSystemMessage(Component.literal("§e[KAOS] Time remaining: " + remainingTime));
            
            // Teleport player back to origin dimension
            // Note: This happens AFTER the change, so we need to send them back
            player.teleportTo(origin,
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot());
        }
    }
}
