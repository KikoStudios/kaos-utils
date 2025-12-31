package com.kaos.mixin;

import com.kaos.events.PortalBlockHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityPortalMixin {
    
    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void onChangeDimension(DimensionTransition transition, CallbackInfoReturnable<Entity> cir) {
        Entity entity = (Entity) (Object) this;
        
        // Only check for players
        if (entity instanceof ServerPlayer player) {
            // Check if the dimension change should be blocked
            if (!PortalBlockHandler.checkPortalEntry(player, transition.newLevel())) {
                // Cancel the dimension change
                cir.setReturnValue(null);
                cir.cancel();
            }
        }
    }
}
