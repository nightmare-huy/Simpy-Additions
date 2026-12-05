package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.menu.CoalGeneratorMenu;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import com.nightmare.simplyadditions.menu.EnergyCellMenu;
import com.nightmare.simplyadditions.menu.EnrichmentChamberMenu;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import com.nightmare.simplyadditions.menu.SimplyAssemblerMenu;
import com.nightmare.simplyadditions.menu.SolarPanelMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SimplyAdditions.MOD_ID);

    public static final RegistryObject<MenuType<GrowthAcceleratorMenu>> GROWTH_ACCELERATOR =
            MENUS.register("growth_accelerator", () -> IForgeMenuType.create(GrowthAcceleratorMenu::new));

    public static final RegistryObject<MenuType<CoalGeneratorMenu>> COAL_GENERATOR =
            MENUS.register("coal_generator", () -> IForgeMenuType.create(CoalGeneratorMenu::new));

    public static final RegistryObject<MenuType<SolarPanelMenu>> SOLAR_PANEL =
            MENUS.register("solar_panel", () -> IForgeMenuType.create(SolarPanelMenu::new));

    public static final RegistryObject<MenuType<EnrichmentChamberMenu>> ENRICHMENT_CHAMBER =
            MENUS.register("enrichment_chamber", () -> IForgeMenuType.create(EnrichmentChamberMenu::new));

    public static final RegistryObject<MenuType<EnergyCellMenu>> ENERGY_CELL =
            MENUS.register("energy_cell", () -> IForgeMenuType.create(EnergyCellMenu::new));

    public static final RegistryObject<MenuType<ConduitFilterMenu>> CONDUIT_FILTER =
            MENUS.register("conduit_filter", () -> IForgeMenuType.create(ConduitFilterMenu::new));

    public static final RegistryObject<MenuType<SimplyAssemblerMenu>> SIMPLY_ASSEMBLER =
            MENUS.register("simply_assembler", () -> IForgeMenuType.create(SimplyAssemblerMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
