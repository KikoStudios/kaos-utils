package com.kaos.timer;

public class GameTimer {
    private long elapsedTicks;
    private boolean running;
    private long startTime;
    
    public GameTimer() {
        this.elapsedTicks = 0;
        this.running = false;
        this.startTime = 0;
    }
    
    /**
     * Start the timer
     */
    public void start() {
        if (!running) {
            running = true;
            startTime = System.currentTimeMillis();
        }
    }
    
    /**
     * Stop the timer
     */
    public void stop() {
        running = false;
    }
    
    /**
     * Pause the timer
     */
    public void pause() {
        running = false;
    }
    
    /**
     * Resume the timer
     */
    public void resume() {
        if (!running) {
            running = true;
            startTime = System.currentTimeMillis();
        }
    }
    
    /**
     * Reset the timer
     */
    public void reset() {
        elapsedTicks = 0;
        running = false;
        startTime = 0;
    }
    
    /**
     * Tick the timer (called every game tick)
     */
    public void tick() {
        if (running) {
            elapsedTicks++;
        }
    }
    
    /**
     * Get elapsed time in ticks
     */
    public long getElapsedTicks() {
        return elapsedTicks;
    }
    
    /**
     * Get elapsed time in seconds
     */
    public long getElapsedSeconds() {
        return elapsedTicks / 20; // 20 ticks per second
    }
    
    /**
     * Format the elapsed time as HH:MM:SS
     */
    public String getFormattedTime() {
        long totalSeconds = getElapsedSeconds();
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
    
    /**
     * Check if timer is running
     */
    public boolean isRunning() {
        return running;
    }
    
    /**
     * Load timer state from persistent state
     */
    public void loadFromState(TimerPersistentState state) {
        this.elapsedTicks = state.getElapsedTicks();
        this.running = state.isRunning();
        // startTime isn't really used for logic, just internal tracking if needed, 
        // but persistent state is enough.
    }

    /**
     * Load timer state from data (Deprecated)
     */
    public void loadFromData(TimerData data) {
        this.elapsedTicks = data.getElapsedTicks();
        this.running = data.isRunning();
        this.startTime = data.getStartTime();
    }
    
    /**
     * Save timer state to data
     */
    public TimerData saveToData() {
        TimerData data = new TimerData();
        data.setElapsedTicks(elapsedTicks);
        data.setRunning(running);
        data.setStartTime(startTime);
        return data;
    }
}
