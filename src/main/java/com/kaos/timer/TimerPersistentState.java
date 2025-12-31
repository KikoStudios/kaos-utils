package com.kaos.timer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.server.level.ServerLevel;

public class TimerPersistentState extends SavedData {
    private long elapsedTicks;
    private boolean running;
    
    // Key for modification
    private static final String DATA_NAME = "kaos_timer";

    public TimerPersistentState() {
        this.elapsedTicks = 0;
        this.running = false;
    }

    public static TimerPersistentState createFromNbt(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registryLookup) {
        TimerPersistentState state = new TimerPersistentState();
        state.elapsedTicks = tag.getLong("elapsedTicks");
        state.running = tag.getBoolean("running");
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registryLookup) {
        tag.putLong("elapsedTicks", elapsedTicks);
        tag.putBoolean("running", running);
        return tag;
    }

    public static TimerPersistentState getServerState(ServerLevel server) {
        return server.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                TimerPersistentState::new,
                TimerPersistentState::createFromNbt,
                DataFixTypes.LEVEL
            ),
            DATA_NAME
        );
    }

    public long getElapsedTicks() {
        return elapsedTicks;
    }

    public void setElapsedTicks(long elapsedTicks) {
        this.elapsedTicks = elapsedTicks;
        setDirty();
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
        setDirty();
    }
}
