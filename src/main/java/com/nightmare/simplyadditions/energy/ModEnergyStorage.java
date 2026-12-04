package com.nightmare.simplyadditions.energy;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * Custom NeoForge {@link EnergyStorage} implementation supporting change notifications,
 * safe internal generation/consumption (independent of external I/O limits), and NBT helpers.
 */
public class ModEnergyStorage extends EnergyStorage {
    private final Runnable onChanged;

    public ModEnergyStorage(int capacity, int maxReceive, int maxExtract, Runnable onChanged) {
        super(capacity, maxReceive, maxExtract, 0);
        this.onChanged = onChanged != null ? onChanged : () -> {};
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int received = super.receiveEnergy(toReceive, simulate);
        if (received > 0 && !simulate) {
            onChanged.run();
        }
        return received;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        int extracted = super.extractEnergy(toExtract, simulate);
        if (extracted > 0 && !simulate) {
            onChanged.run();
        }
        return extracted;
    }

    /**
     * Adds energy internally (for generators whose external {@code maxReceive} is 0).
     *
     * @return actual FE added to the buffer
     */
    public int addEnergy(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int added = Math.min(this.capacity - this.energy, amount);
        if (added > 0) {
            this.energy += added;
            onChanged.run();
        }
        return added;
    }

    /**
     * Consumes an exact amount of energy internally (for consumers whose external {@code maxExtract} is 0).
     *
     * @return {@code true} if the buffer held enough energy and it was consumed
     */
    public boolean consumeEnergy(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (this.energy < amount) {
            return false;
        }
        this.energy -= amount;
        onChanged.run();
        return true;
    }

    /**
     * Sets the stored energy directly, clamped to {@code [0, capacity]}.
     */
    public void setEnergy(int amount) {
        int clamped = Math.max(0, Math.min(this.capacity, amount));
        if (this.energy != clamped) {
            this.energy = clamped;
            onChanged.run();
        }
    }

    public boolean isFull() {
        return this.energy >= this.capacity;
    }

    public int getMaxExtractRate() {
        return this.maxExtract;
    }

    public int getMaxReceiveRate() {
        return this.maxReceive;
    }

    public void saveToTag(CompoundTag tag, String key) {
        tag.putInt(key, this.energy);
    }

    public void loadFromTag(CompoundTag tag, String key) {
        if (tag.contains(key)) {
            this.energy = Math.max(0, Math.min(this.capacity, tag.getInt(key)));
        }
    }
}
