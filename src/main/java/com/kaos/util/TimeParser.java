package com.kaos.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TimeParser {
    
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d+)([dhms])");
    
    /**
     * Parse a flexible time format string into total seconds
     * Supports: 10d 5h 20m 30s in any order
     * 
     * @param timeString Time string like "10d 5h 20s" or "15m"
     * @return Total seconds, or -1 if invalid
     */
    public static long parseToSeconds(String timeString) {
        if (timeString == null || timeString.trim().isEmpty()) {
            return -1;
        }
        
        long totalSeconds = 0;
        Matcher matcher = TIME_PATTERN.matcher(timeString.toLowerCase());
        
        boolean foundAny = false;
        while (matcher.find()) {
            foundAny = true;
            long value = Long.parseLong(matcher.group(1));
            String unit = matcher.group(2);
            
            switch (unit) {
                case "d": // days
                    totalSeconds += value * 86400;
                    break;
                case "h": // hours
                    totalSeconds += value * 3600;
                    break;
                case "m": // minutes
                    totalSeconds += value * 60;
                    break;
                case "s": // seconds
                    totalSeconds += value;
                    break;
            }
        }
        
        return foundAny ? totalSeconds : -1;
    }
    
    /**
     * Parse a time string into total ticks (20 ticks = 1 second)
     * 
     * @param timeString Time string like "10d 5h 20s"
     * @return Total ticks, or -1 if invalid
     */
    public static long parseToTicks(String timeString) {
        long seconds = parseToSeconds(timeString);
        return seconds >= 0 ? seconds * 20 : -1;
    }
    
    /**
     * Format seconds into a readable time string
     * 
     * @param totalSeconds Total seconds
     * @return Formatted string like "10d 5h 20m 30s"
     */
    public static String formatSeconds(long totalSeconds) {
        if (totalSeconds < 0) {
            return "0s";
        }
        
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        
        StringBuilder result = new StringBuilder();
        
        if (days > 0) {
            result.append(days).append("d ");
        }
        if (hours > 0) {
            result.append(hours).append("h ");
        }
        if (minutes > 0) {
            result.append(minutes).append("m ");
        }
        if (seconds > 0 || result.length() == 0) {
            result.append(seconds).append("s");
        }
        
        return result.toString().trim();
    }
    
    /**
     * Format ticks into a readable time string
     * 
     * @param totalTicks Total ticks (20 ticks = 1 second)
     * @return Formatted string like "10d 5h 20m 30s"
     */
    public static String formatTicks(long totalTicks) {
        return formatSeconds(totalTicks / 20);
    }
    
    /**
     * Get current time in milliseconds
     */
    public static long getCurrentTimeMillis() {
        return System.currentTimeMillis();
    }
    
    /**
     * Calculate unlock time from current time and duration
     * 
     * @param durationSeconds Duration in seconds
     * @return Unlock timestamp in milliseconds
     */
    public static long calculateUnlockTime(long durationSeconds) {
        return getCurrentTimeMillis() + (durationSeconds * 1000);
    }
    
    /**
     * Get remaining time in seconds until unlock
     * 
     * @param unlockTimeMillis Unlock timestamp in milliseconds
     * @return Remaining seconds, or 0 if already unlocked
     */
    public static long getRemainingSeconds(long unlockTimeMillis) {
        long remaining = (unlockTimeMillis - getCurrentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }
}
