package com.simpy.simpyadditions.registry;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.menu.CoalGeneratorMenu;
import com.simpy.simpyadditions.menu.ConduitFilterMenu;
import com.simpy.simpyadditions.menu.EnergyCellMenu;
import com.simpy.simpyadditions.menu.EnrichmentChamberMenu;
import com.simpy.simpyadditions.menu.GrowthAcceleratorMenu;
import com.simpy.simpyadditions.menu.SimpyAssemblerMenu;
import com.simpy.simpyadditions.menu.SolarPanelMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SimpyAdditions.MOD_ID);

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

    public static final DeferredHolder<MenuType<?>, MenuType<SimpyAssemblerMenu>> SIMPY_ASSEMBLER =
            MENUS.register("simpy_assembler", () -> IMenuTypeExtension.create(SimpyAssemblerMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
