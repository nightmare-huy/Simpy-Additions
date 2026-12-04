package com.nightmare.simplyadditions.energy;

import com.nightmare.simplyadditions.util.SideIoMode;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Overflow-safe 64-bit {@code long}-backed implementation of NeoForge {@link IEnergyStorage}.
 * Required for massive Skyblock buffers such as the 2,000,000,000 FE (2G FE) Simplyrium Energy Cell
 * and {@code Integer.MAX_VALUE} FE/t Supercharged Energy Conduits.
 */
public class LongEnergyStorage implements IEnergyStorage {
    private final long capacity;
    private final long maxReceive;
    private final long maxExtract;
    private final Runnable onChanged;
    private long energy;

    public LongEnergyStorage(long capacity, long maxReceive, long maxExtract, Runnable onChanged) {
        this.capacity = Math.max(0L, capacity);
        this.maxReceive = Math.max(0L, maxReceive);
        this.maxExtract = Math.max(0L, maxExtract);
        this.onChanged = onChanged != null ? onChanged : () -> {};
    }

    public long receiveEnergyLong(long toReceive, boolean simulate) {
        if (toReceive <= 0L || maxReceive <= 0L) {
            return 0L;
        }
        long space = capacity - energy;
        long accepted = Math.min(space, Math.min(maxReceive, toReceive));
        if (accepted > 0L && !simulate) {
            energy += accepted;
            onChanged.run();
        }
        return accepted;
    }

    public long extractEnergyLong(long toExtract, boolean simulate) {
        if (toExtract <= 0L || maxExtract <= 0L) {
            return 0L;
        }
        long extracted = Math.min(energy, Math.min(maxExtract, toExtract));
        if (extracted > 0L && !simulate) {
            energy -= extracted;
            onChanged.run();
        }
        return extracted;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        if (toReceive <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, receiveEnergyLong(toReceive, simulate));
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        if (toExtract <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, extractEnergyLong(toExtract, simulate));
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, energy);
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, capacity);
    }

    public long getEnergyStoredLong() {
        return energy;
    }

    public long getMaxEnergyStoredLong() {
        return capacity;
    }

    public long getMaxReceiveLong() {
        return maxReceive;
    }

    public long getMaxExtractLong() {
        return maxExtract;
    }

    public void setEnergyLong(long value) {
        long clamped = Math.max(0L, Math.min(capacity, value));
        if (this.energy != clamped) {
            this.energy = clamped;
            onChanged.run();
        }
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0L;
    }

    @Override
    public boolean canReceive() {
        return maxReceive > 0L;
    }

    public void saveToTag(CompoundTag tag, String key) {
        tag.putLong(key, energy);
    }

    public void loadFromTag(CompoundTag tag, String key) {
        if (tag.contains(key)) {
            this.energy = Math.max(0L, Math.min(capacity, tag.getLong(key)));
        }
    }

    /**
     * Returns a directional capability view honoring a face's {@link SideIoMode}.
     * Returns {@code null} when {@link SideIoMode#DISABLED}.
     */
    @Nullable
    public IEnergyStorage viewForMode(SideIoMode mode) {
        if (mode == SideIoMode.DISABLED) {
            return null;
        }
        return new SidedView(this, mode.allowsInput(), mode.allowsOutput());
    }

    public static final class SidedView implements IEnergyStorage {
        private final LongEnergyStorage delegate;
        private final boolean allowReceive;
        private final boolean allowExtract;

        private SidedView(LongEnergyStorage delegate, boolean allowReceive, boolean allowExtract) {
            this.delegate = delegate;
            this.allowReceive = allowReceive;
            this.allowExtract = allowExtract;
        }

        public LongEnergyStorage getDelegate() {
            return delegate;
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            return allowReceive ? delegate.receiveEnergy(toReceive, simulate) : 0;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return allowExtract ? delegate.extractEnergy(toExtract, simulate) : 0;
        }

        @Override
        public int getEnergyStored() {
            return delegate.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return delegate.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return allowExtract && delegate.canExtract();
        }

        @Override
        public boolean canReceive() {
            return allowReceive && delegate.canReceive();
        }
    }
}
