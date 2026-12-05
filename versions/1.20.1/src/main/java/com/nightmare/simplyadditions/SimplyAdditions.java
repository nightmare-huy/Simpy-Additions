package com.nightmare.simplyadditions;

import com.mojang.logging.LogUtils;
import com.nightmare.simplyadditions.network.ModNetworking;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModCreativeTabs;
import com.nightmare.simplyadditions.registry.ModItems;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.registry.ModRecipes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import org.slf4j.Logger;

/**
 * Main entrypoint for Simply Additions by Nightmare (Minecraft 1.20.1 / Forge).
 */
@Mod(SimplyAdditions.MOD_ID)
public class SimplyAdditions {
    public static final String MOD_ID = "simplyadditions";
    /** Previous mod ID retained for legacy save-migration remapping. */
    public static final String LEGACY_MOD_ID = "simpyadditions";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SimplyAdditions() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(this::onCommonSetup);
        MinecraftForge.EVENT_BUS.addListener(this::onMissingMappings);

        LOGGER.info("Simply Additions initialized.");
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetworking::register);
    }

    public static ResourceLocation remapLegacy(ResourceLocation oldId) {
        if (!LEGACY_MOD_ID.equals(oldId.getNamespace())) {
            return oldId;
        }
        String oldPath = oldId.getPath();
        String newPath = switch (oldPath) {
            case "simpy_wrench" -> "simply_wrench";
            case "simpy_assembler" -> "simply_assembler";
            default -> oldPath.replace("simpyrium", "simplyrium");
        };
        return id(newPath);
    }

    /**
     * Remaps any legacy {@code simpyadditions:*} registry IDs onto {@code simplyadditions:*}.
     */
    private void onMissingMappings(MissingMappingsEvent event) {
        for (MissingMappingsEvent.Mapping<Block> mapping : event.getMappings(ForgeRegistries.Keys.BLOCKS, LEGACY_MOD_ID)) {
            Block target = ForgeRegistries.BLOCKS.getValue(remapLegacy(mapping.getKey()));
            if (target != null) {
                mapping.remap(target);
            }
        }
        for (MissingMappingsEvent.Mapping<Item> mapping : event.getMappings(ForgeRegistries.Keys.ITEMS, LEGACY_MOD_ID)) {
            Item target = ForgeRegistries.ITEMS.getValue(remapLegacy(mapping.getKey()));
            if (target != null) {
                mapping.remap(target);
            }
        }
        for (MissingMappingsEvent.Mapping<BlockEntityType<?>> mapping : event.getMappings(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES, LEGACY_MOD_ID)) {
            BlockEntityType<?> target = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(remapLegacy(mapping.getKey()));
            if (target != null) {
                mapping.remap(target);
            }
        }
        for (MissingMappingsEvent.Mapping<MenuType<?>> mapping : event.getMappings(ForgeRegistries.Keys.MENU_TYPES, LEGACY_MOD_ID)) {
            MenuType<?> target = ForgeRegistries.MENU_TYPES.getValue(remapLegacy(mapping.getKey()));
            if (target != null) {
                mapping.remap(target);
            }
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public static ResourceLocation legacyId(String path) {
        return new ResourceLocation(LEGACY_MOD_ID, path);
    }
}
