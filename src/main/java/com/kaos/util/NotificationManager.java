package com.kaos.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;

import java.util.List;

public class NotificationManager {
    
    /**
     * Send title and subtitle to all players
     */
    public static void broadcastTitle(MinecraftServer server, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (server == null) return;
        
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
        }
    }
    
    /**
     * Send title and subtitle to a specific player
     */
    public static void sendTitle(ServerPlayer player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        // Set animation timings
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        
        // Send title
        if (title != null && !title.isEmpty()) {
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        }
        
        // Send subtitle
        if (subtitle != null && !subtitle.isEmpty()) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
        }
    }
    
    /**
     * Play sound to all players
     */
    public static void broadcastSound(MinecraftServer server, String soundId, float volume, float pitch) {
        if (server == null) return;
        
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            playSound(player, soundId, volume, pitch);
        }
    }
    
    /**
     * Play sound to a specific player
     */
    public static void playSound(ServerPlayer player, String soundId, float volume, float pitch) {
        try {
            ResourceLocation soundLocation = ResourceLocation.parse(soundId.toLowerCase());
            var soundEventHolder = BuiltInRegistries.SOUND_EVENT.getHolder(soundLocation);
            
            if (soundEventHolder.isPresent()) {
                player.connection.send(new ClientboundSoundPacket(
                    soundEventHolder.get(),
                    SoundSource.MASTER,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    volume,
                    pitch,
                    player.getRandom().nextLong()
                ));
            }
        } catch (Exception e) {
            // Invalid sound ID, ignore
        }
    }
    
    /**
     * Broadcast event with title and sound
     */
    public static void broadcastEvent(MinecraftServer server, String title, String subtitle, String soundId) {
        broadcastTitle(server, title, subtitle, 10, 70, 20);
        broadcastSound(server, soundId, 1.0f, 1.0f);
    }
    
    /**
     * Broadcast chat message to all players
     */
    public static void broadcastMessage(MinecraftServer server, String message) {
        if (server == null) return;
        
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            player.sendSystemMessage(Component.literal(message));
        }
    }
}
