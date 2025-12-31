package com.kaos.events;

import com.kaos.lobby.LobbyManager;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;

public class LobbyProtectionHandler {

    public static void register() {
         // Prevent breaking blocks
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (shouldCancelInteraction(world, pos, player)) {
                return false; // Cancel event
            }
            return true;
        });
        
        // Prevent placing blocks/interacting (UseBlock)
        // If they try to place a block against a lobby block, cancel it.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
             if (shouldCancelInteraction(world, hitResult.getBlockPos(), player)) {
                 return InteractionResult.FAIL;
             }
             return InteractionResult.PASS;
        });
        
        // Attack Callback (Left Click) - mostly covered by Break event but can prevent partial breaking visuals
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (shouldCancelInteraction(world, pos, player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    private static boolean shouldCancelInteraction(Level world, BlockPos pos, Player player) {
        if (world.isClientSide) return false;
        
        // If player is admin/creative, maybe allow?
        // User asked: "make all the stuff in the platform undestroyable".
        // Usually admins want to edit things, so let's allow Creative Mode players to break it.
        if (player.isCreative() && player.hasPermissions(2)) return false;
        
        return LobbyManager.getInstance().isBlockProtected(pos);
    }
}
