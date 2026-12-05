package com.nightmare.simplyadditions.compat;

import com.nightmare.simplyadditions.SimplyAdditions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Zero-crash soft-dependency bridge for <b>Mekanism 10.4 (Minecraft 1.20.1 / Forge)</b>
 * chemicals (Gas, Infusion, Pigment, Slurry via {@code mekanism.common.capabilities.Capabilities}
 * and {@code mekanism.api.chemical.IChemicalHandler}).
 * <p>
 * When Mekanism is absent, every method safely no-ops without loading any Mekanism class.
 */
public final class MekanismChemicalBridge {
    private static final String MEKANISM_MOD_ID = "mekanism";
    private static boolean initialized = false;
    private static boolean available = false;

    private static final List<Capability<?>> CHEMICAL_CAPS = new ArrayList<>();
    private static Object actionExecute;
    private static Object actionSimulate;
    private static Method getTanksMethod;
    private static Method getChemicalInTankMethod;
    private static Method extractChemicalMethod;
    private static Method insertChemicalMethod;
    private static Method stackIsEmptyMethod;
    private static Method stackGetAmountMethod;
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
            Class<?> capsClass = Class.forName("mekanism.common.capabilities.Capabilities");
            Class<?> handlerClass = Class.forName("mekanism.api.chemical.IChemicalHandler");
            Class<?> stackClass = Class.forName("mekanism.api.chemical.ChemicalStack");
            Class<?> actionClass = Class.forName("mekanism.api.Action");

            for (String fieldName : List.of("GAS_HANDLER", "INFUSION_HANDLER", "PIGMENT_HANDLER", "SLURRY_HANDLER")) {
                try {
                    Field f = capsClass.getField(fieldName);
                    Object val = f.get(null);
                    if (val instanceof Capability<?> cap) {
                        CHEMICAL_CAPS.add(cap);
                    }
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (CHEMICAL_CAPS.isEmpty()) {
                available = false;
                return;
            }

            actionExecute = Enum.valueOf((Class<Enum>) actionClass, "EXECUTE");
            actionSimulate = Enum.valueOf((Class<Enum>) actionClass, "SIMULATE");

            getTanksMethod = handlerClass.getMethod("getTanks");
            getChemicalInTankMethod = handlerClass.getMethod("getChemicalInTank", int.class);
            extractChemicalMethod = handlerClass.getMethod("extractChemical", int.class, long.class, actionClass);
            insertChemicalMethod = handlerClass.getMethod("insertChemical", stackClass, actionClass);

            stackIsEmptyMethod = stackClass.getMethod("isEmpty");
            stackGetAmountMethod = stackClass.getMethod("getAmount");
            try {
                stackGetTypeRegistryNameMethod = stackClass.getMethod("getTypeRegistryName");
            } catch (NoSuchMethodException ignored) {
                stackGetTypeRegistryNameMethod = null;
            }

            available = true;
            SimplyAdditions.LOGGER.info("Mekanism detected — IChemicalHandler conduit support enabled ({} capabilities).", CHEMICAL_CAPS.size());
        } catch (Throwable t) {
            available = false;
            SimplyAdditions.LOGGER.warn("Mekanism detected, but IChemicalHandler bridge could not initialize: {}", t.toString());
        }
    }

    public static boolean hasHandler(Level level, BlockPos pos, Direction accessFace) {
        if (!isAvailable() || !level.isLoaded(pos)) {
            return false;
        }
        try {
            BlockEntity be = level.getBlockEntity(pos);
            if (be == null) {
                return false;
            }
            for (Capability<?> cap : CHEMICAL_CAPS) {
                if (be.getCapability(cap, accessFace).isPresent()) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    public static long transfer(
            Level level,
            BlockPos srcPos,
            Direction srcFace,
            BlockPos dstPos,
            Direction dstFace,
            long maxAmount,
            @Nullable Predicate<ResourceLocation> chemicalFilter
    ) {
        if (maxAmount <= 0L || !isAvailable() || !level.isLoaded(srcPos) || !level.isLoaded(dstPos)) {
            return 0L;
        }
        try {
            BlockEntity srcBe = level.getBlockEntity(srcPos);
            BlockEntity dstBe = level.getBlockEntity(dstPos);
            if (srcBe == null || dstBe == null) {
                return 0L;
            }
            long remainingBudget = maxAmount;
            long totalMoved = 0L;

            for (Capability<?> cap : CHEMICAL_CAPS) {
                if (remainingBudget <= 0L) {
                    break;
                }
                Object src = srcBe.getCapability(cap, srcFace).orElse(null);
                Object dst = dstBe.getCapability(cap, dstFace).orElse(null);
                if (src == null || dst == null) {
                    continue;
                }

                int tanks = (Integer) getTanksMethod.invoke(src);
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
            }
            return totalMoved;
        } catch (Throwable t) {
            return 0L;
        }
    }
}
