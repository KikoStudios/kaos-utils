package com.kaos.mixin.client;

import com.kaos.client.render.TeamIconRenderer;
import com.kaos.client.team.ClientTeamManager;
import com.kaos.team.Team;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    
    @Shadow public abstract Font getFont();

    @Inject(method = "shouldShowName", at = @At("HEAD"), cancellable = true)
    private void shouldShowName(T entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player) {
            Minecraft mc = Minecraft.getInstance();
            if (entity == mc.player && mc.options.getCameraType().isMirrored()) {
                // Should potentially show name in third person if not in first person
                // standard Minecraft logic hides it for self.
                // We want to force it if requested, but let's be careful not to override sneaking hiding
                if (!entity.isCrouching() && !entity.isInvisible()) {
                     cir.setReturnValue(true);
                }
            }
        }
    }
    
    @Inject(method = "renderNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"))
    private void renderTeamIcon(T entity, Component displayName, PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (entity instanceof Player player) {
            Team team = ClientTeamManager.getInstance().getPlayerTeam(player.getUUID());
            if (team != null) {
                String iconUrl = team.getIconUrl();
                // If has icon URL or local data marker
                if (iconUrl != null && !iconUrl.isEmpty()) {
                    ResourceLocation icon = TeamIconRenderer.getInstance().getTeamIcon(team.getName(), iconUrl);
                    if (icon != null) {
                        poseStack.pushPose();
                        // Position adjustment - move to left of name
                        // Calculate text width
                        int width = getFont().width(displayName);
                        float textScale = 0.25F; // Roughly matches default name tag scale? 
                        // Actually renderNameTag scales poseStack already.
                        // We are inside renderNameTag, so poseStack is scaled.
                        
                        // Standard name tag rendering centers the name.
                        // x = -width / 2.
                         
                        float x = -width / 2.0f - 12; // 10px icon + 2px padding
                        float y = -2.0f; // Center vertically roughly
                        
                        // Bind texture
                        RenderSystem.setShaderTexture(0, icon);
                        RenderSystem.enableDepthTest();
                        
                        // Draw 8x8 icon (or 10x10)
                        float size = 9.0f;
                        
                        renderIcon(poseStack, buffer, x, y, size, icon);
                        
                        poseStack.popPose();
                    }
                }
            }
        }
    }
    
    // Helper to render quad
    private void renderIcon(PoseStack poseStack, MultiBufferSource buffer, float x, float y, float size, ResourceLocation texture) {
        // Use entityTranslucent for better compatibility with transparency and depth
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        Matrix4f matrix4f = poseStack.last().pose();
        
        // Quad coords
        float x1 = x;
        float x2 = x + size;
        float y1 = y;
        float y2 = y + size;
        
        // Z offset - needs to be handled carefully. 
        // Nametags are usually rendered with specific depth handling.
        // Try a safe small negative z to be in front, but entityTranslucent handles depth mostly.
        float z = 0.0f; 
        
        // In 1.21, use addVertex directly
        // Light is typically packedLight passed to method.
        // Overlay is OverlayTexture.NO_OVERLAY
        
        // Bottom Left
        vertexConsumer.addVertex(matrix4f, x1, y2, z)
            .setColor(255, 255, 255, 255)
            .setUv(0.0F, 1.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880) // Full brightness for icon
            .setNormal(0, 1, 0);
            
        // Bottom Right
        vertexConsumer.addVertex(matrix4f, x2, y2, z)
            .setColor(255, 255, 255, 255)
            .setUv(1.0F, 1.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0, 1, 0);
            
        // Top Right
        vertexConsumer.addVertex(matrix4f, x2, y1, z)
            .setColor(255, 255, 255, 255)
            .setUv(1.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0, 1, 0);
            
        // Top Left
        vertexConsumer.addVertex(matrix4f, x1, y1, z)
            .setColor(255, 255, 255, 255)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0, 1, 0);
    }
}
