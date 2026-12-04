package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.menu.CoalGeneratorMenu;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import com.nightmare.simplyadditions.menu.EnergyCellMenu;
import com.nightmare.simplyadditions.menu.EnrichmentChamberMenu;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import com.nightmare.simplyadditions.menu.SimplyAssemblerMenu;
import com.nightmare.simplyadditions.menu.SolarPanelMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SimplyAdditions.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<GrowthAcceleratorMenu>> GROWTH_ACCELERATOR =
            MENUS.register("growth_accelerator", () -> IMenuTypeExtension.create(GrowthAcceleratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<CoalGeneratorMenu>> COAL_GENERATOR =
            MENUS.register("coal_generator", () -> IMenuTypeExtension.create(CoalGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SolarPanelMenu>> SOLAR_PANEL =
            MENUS.register("solar_panel", () -> IMenuTypeExtension.create(SolarPanelMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnrichmentChamberMenu>> ENRICHMENT_CHAMBER =
            MENUS.register("enrichment_chamber", () -> IMenuTypeExtension.create(EnrichmentChamberMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnergyCellMenu>> ENERGY_CELL =
            MENUS.register("energy_cell", () -> IMenuTypeExtension.create(EnergyCellMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ConduitFilterMenu>> CONDUIT_FILTER =
            MENUS.register("conduit_filter", () -> IMenuTypeExtension.create(ConduitFilterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SimplyAssemblerMenu>> SIMPLY_ASSEMBLER =
            MENUS.register("simply_assembler", () -> IMenuTypeExtension.create(SimplyAssemblerMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.getEntries().forEach(holder -> {
            String newPath = holder.getId().getPath();
            String oldPath = newPath.equals("simply_assembler") ? "simpy_assembler" : newPath;
            MENUS.addAlias(SimplyAdditions.legacyId(oldPath), holder.getId());
        });
        MENUS.register(modEventBus);
    }
}
