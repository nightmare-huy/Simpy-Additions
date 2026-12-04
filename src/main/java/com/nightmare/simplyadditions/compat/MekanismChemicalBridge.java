package com.nightmare.simplyadditions.compat;

import com.nightmare.simplyadditions.SimplyAdditions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.function.Predicate;

/**
 * Zero-crash soft-dependency bridge for <b>Mekanism 10.7+ (Minecraft 1.21.1)</b> unified chemicals
 * ({@code mekanism.api.chemical.IChemicalHandler} / {@code mekanism:chemical_handler}).
 * <p>
 * When Mekanism is absent, every method safely no-ops without loading any Mekanism class.
 * When Mekanism is installed (e.g. ATM10 TTS), Chemical Conduits transfer gases, infuse types,
 * pigments, and slurries using 64-bit {@code long} amounts up to {@code Integer.MAX_VALUE} mB/t.
 */
public final class MekanismChemicalBridge {
    private static final String MEKANISM_MOD_ID = "mekanism";
    private static boolean initialized = false;
    private static boolean available = false;

    @Nullable
    private static BlockCapability<Object, Direction> chemicalBlockCap;
    private static Object actionExecute;
    private static Object actionSimulate;
    private static Method getTanksMethod;
    private static Method getChemicalInTankMethod;
    private static Method extractChemicalMethod;
    private static Method insertChemicalMethod;
    private static Method stackIsEmptyMethod;
    private static Method stackGetAmountMethod;
    private static Method stackCopyWithAmountMethod;
    private static Method stackGetTypeRegistryNameMethod;

    private MekanismChemicalBridge() {
    }

    public static boolean isAvailable() {
        ensureInit();
        return available;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static synchronized void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!ModList.get().isLoaded(MEKANISM_MOD_ID)) {
            available = false;
            return;
        }
        try {
            Class<?> handlerClass = Class.forName("mekanism.api.chemical.IChemicalHandler");
            Class<?> stackClass = Class.forName("mekanism.api.chemical.ChemicalStack");
            Class<?> actionClass = Class.forName("mekanism.api.Action");

            chemicalBlockCap = (BlockCapability<Object, Direction>) (BlockCapability) BlockCapability.createSided(
                    ResourceLocation.fromNamespaceAndPath(MEKANISM_MOD_ID, "chemical_handler"),
                    handlerClass
            );
            actionExecute = Enum.valueOf((Class<Enum>) actionClass, "EXECUTE");
            actionSimulate = Enum.valueOf((Class<Enum>) actionClass, "SIMULATE");

            getTanksMethod = handlerClass.getMethod("getChemicalTanks");
            getChemicalInTankMethod = handlerClass.getMethod("getChemicalInTank", int.class);
            extractChemicalMethod = handlerClass.getMethod("extractChemical", int.class, long.class, actionClass);
            insertChemicalMethod = handlerClass.getMethod("insertChemical", stackClass, actionClass);

            stackIsEmptyMethod = stackClass.getMethod("isEmpty");
            stackGetAmountMethod = stackClass.getMethod("getAmount");
            stackCopyWithAmountMethod = stackClass.getMethod("copyWithAmount", long.class);
            try {
                stackGetTypeRegistryNameMethod = stackClass.getMethod("getTypeRegistryName");
            } catch (NoSuchMethodException ignored) {
                stackGetTypeRegistryNameMethod = null;
            }

            available = true;
            SimplyAdditions.LOGGER.info("Mekanism detected — unified IChemicalHandler conduit support enabled.");
        } catch (Throwable t) {
            available = false;
            SimplyAdditions.LOGGER.warn("Mekanism detected, but IChemicalHandler bridge could not initialize: {}", t.toString());
        }
    }

    public static boolean hasHandler(Level level, BlockPos pos, Direction accessFace) {
        if (!isAvailable() || chemicalBlockCap == null) {
            return false;
        }
        try {
            return level.getCapability(chemicalBlockCap, pos, accessFace) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Transfers up to {@code maxAmount} mB of unified Mekanism chemical from {@code srcPos} (face {@code srcFace})
     * into {@code dstPos} (face {@code dstFace}), respecting an optional chemical registry-name filter.
     *
     * @return actual mB transferred
     */
    public static long transfer(
            Level level,
            BlockPos srcPos,
            Direction srcFace,
            BlockPos dstPos,
            Direction dstFace,
            long maxAmount,
            @Nullable Predicate<ResourceLocation> chemicalFilter
    ) {
        if (maxAmount <= 0L || !isAvailable() || chemicalBlockCap == null) {
            return 0L;
        }
        try {
            Object src = level.getCapability(chemicalBlockCap, srcPos, srcFace);
            if (src == null) {
                return 0L;
            }
            Object dst = level.getCapability(chemicalBlockCap, dstPos, dstFace);
            if (dst == null) {
                return 0L;
            }

            int tanks = (Integer) getTanksMethod.invoke(src);
            long remainingBudget = maxAmount;
            long totalMoved = 0L;

            for (int tank = 0; tank < tanks && remainingBudget > 0L; tank++) {
                Object inTank = getChemicalInTankMethod.invoke(src, tank);
                if (inTank == null || (Boolean) stackIsEmptyMethod.invoke(inTank)) {
                    continue;
                }
                if (chemicalFilter != null && stackGetTypeRegistryNameMethod != null) {
                    Object regName = stackGetTypeRegistryNameMethod.invoke(inTank);
                    if (regName instanceof ResourceLocation rl && !chemicalFilter.test(rl)) {
                        continue;
                    }
                }

                Object simulatedExtract = extractChemicalMethod.invoke(src, tank, remainingBudget, actionSimulate);
                if (simulatedExtract == null || (Boolean) stackIsEmptyMethod.invoke(simulatedExtract)) {
                    continue;
                }
                long extractable = (Long) stackGetAmountMethod.invoke(simulatedExtract);
                if (extractable <= 0L) {
                    continue;
                }

                Object simulatedRemainder = insertChemicalMethod.invoke(dst, simulatedExtract, actionSimulate);
                long remainderAmt = (simulatedRemainder == null || (Boolean) stackIsEmptyMethod.invoke(simulatedRemainder))
                        ? 0L
                        : (Long) stackGetAmountMethod.invoke(simulatedRemainder);
                long accepted = extractable - remainderAmt;
                if (accepted <= 0L) {
                    continue;
                }

                Object actualExtracted = extractChemicalMethod.invoke(src, tank, accepted, actionExecute);
                if (actualExtracted == null || (Boolean) stackIsEmptyMethod.invoke(actualExtracted)) {
                    continue;
                }
                long actualAmt = (Long) stackGetAmountMethod.invoke(actualExtracted);
                Object leftover = insertChemicalMethod.invoke(dst, actualExtracted, actionExecute);
                long leftoverAmt = (leftover == null || (Boolean) stackIsEmptyMethod.invoke(leftover))
                        ? 0L
                        : (Long) stackGetAmountMethod.invoke(leftover);
                long moved = Math.max(0L, actualAmt - leftoverAmt);
                totalMoved += moved;
                remainingBudget -= moved;
            }
            return totalMoved;
        } catch (Throwable t) {
            return 0L;
        }
    }
}
