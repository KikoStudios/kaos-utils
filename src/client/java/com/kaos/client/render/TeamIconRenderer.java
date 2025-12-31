package com.kaos.client.render;

import com.kaos.KaosUtilities;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class TeamIconRenderer {
    private static TeamIconRenderer instance;
    private Map<String, ResourceLocation> iconCache;
    private Map<String, DynamicTexture> textureCache;
    private Map<String, Boolean> loadingStatus;
    
    private TeamIconRenderer() {
        this.iconCache = new HashMap<>();
        this.textureCache = new HashMap<>();
        this.loadingStatus = new HashMap<>();
    }
    
    public static TeamIconRenderer getInstance() {
        if (instance == null) {
            instance = new TeamIconRenderer();
        }
        return instance;
    }
    
    public ResourceLocation getTeamIcon(String teamName, String iconUrl) {
        if (teamName == null || iconUrl == null) return null;
        
        if (iconCache.containsKey(teamName)) {
            return iconCache.get(teamName);
        }
        
        // If local data or URL, trigger load if not loading
        if (!loadingStatus.getOrDefault(teamName, false)) {
            if ("local_data".equals(iconUrl)) {
                // Bytes should be cached elsewhere or passed here. 
                // For now, assume cacheIconData was called. 
                // If not ready, it will return null and maybe re-trigger if logic allows.
            } else {
                loadIconFromUrl(teamName, iconUrl);
            }
        }
        
        return null; // Return null while loading
    }
    
    public void cacheIconData(String teamName, byte[] data) {
         try {
             // Validate data size?
             if (data.length > 1024 * 1024) { // 1MB limit for safety, though server should enforce
                 KaosUtilities.LOGGER.warn("Ignored large icon for team {} (>1MB)", teamName);
                 return;
             }
             
             NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
             registerTexture(teamName, image);
         } catch (IOException e) {
             KaosUtilities.LOGGER.error("Failed to load local team icon for " + teamName, e);
         }
    }
    
    private void loadIconFromUrl(String teamName, String urlStr) {
        loadingStatus.put(teamName, true);
        KaosUtilities.LOGGER.info("Starting icon download for team {}: {}", teamName, urlStr);
        
        CompletableFuture.runAsync(() -> {
            try {
                URL url = new URL(urlStr);
                // 5 second timeout
                java.net.URLConnection connection = url.openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                
                try (InputStream is = connection.getInputStream()) {
                    NativeImage image = NativeImage.read(is);
                    // Process on main thread
                    Minecraft.getInstance().execute(() -> {
                        registerTexture(teamName, image);
                        loadingStatus.put(teamName, false);
                        KaosUtilities.LOGGER.info("Successfully loaded icon for team {}", teamName);
                    });
                }
            } catch (Exception e) {
                KaosUtilities.LOGGER.error("Failed to download team icon: " + urlStr, e);
                loadingStatus.put(teamName, false);
            }
        });
    }
    
    private void registerTexture(String teamName, NativeImage image) {
        // Clean up old texture if exists to prevent memory leak
        destroyTeamIcon(teamName);
        
        DynamicTexture texture = new DynamicTexture(image);
        ResourceLocation location = Minecraft.getInstance().getTextureManager().register("team_icon/" + teamName, texture);
        iconCache.put(teamName, location);
        textureCache.put(teamName, texture);
    }
    
    public void destroyTeamIcon(String teamName) {
        if (textureCache.containsKey(teamName)) {
            DynamicTexture texture = textureCache.get(teamName);
            texture.close(); // Important: Frees GPU memory and NativeImage
            textureCache.remove(teamName);
        }
        if (iconCache.containsKey(teamName)) {
            ResourceLocation loc = iconCache.get(teamName);
            Minecraft.getInstance().getTextureManager().release(loc);
            iconCache.remove(teamName);
        }
        loadingStatus.remove(teamName);
    }
    
    public void clearAll() {
        for (String team : new java.util.HashSet<>(textureCache.keySet())) {
            destroyTeamIcon(team);
        }
    }
}
