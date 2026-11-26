package com.battlecraft.pneumaticexpress;

import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.battlecraft.pneumaticexpress.registry.ModBlockEntities;
import com.battlecraft.pneumaticexpress.registry.ModBlocks;
import com.battlecraft.pneumaticexpress.registry.ModItems;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import com.battlecraft.pneumaticexpress.transport.PneumaticPipeItemHandler;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllCreativeModeTabs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CreatePneumaticExpress.MOD_ID)
public class CreatePneumaticExpress {
    public static final String MOD_ID = "create_pneumatic_express";
    public static final String MOD_NAME = "Create: Pneumatic Express";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public CreatePneumaticExpress(IEventBus modEventBus) {
        LOGGER.info("Initializing {}", MOD_NAME);

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModSounds.register(modEventBus);
        com.battlecraft.pneumaticexpress.particle.ModParticles.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::addCreativeTabItems);
        modEventBus.addListener(PneumaticPacketHandler::registerPayloads);

        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            com.battlecraft.pneumaticexpress.client.PneumaticsClient.initClient(modEventBus);
            net.neoforged.fml.ModLoadingContext.get().getActiveContainer().registerConfig(
                    net.neoforged.fml.config.ModConfig.Type.CLIENT,
                    com.battlecraft.pneumaticexpress.config.ModConfig.CLIENT_SPEC
            );
        }

        NeoForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("{} common setup complete.", MOD_NAME);
    }

    private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(AllCreativeModeTabs.BASE_CREATIVE_TAB.getKey())) {
            event.insertAfter(
                    new ItemStack(AllBlocks.FLUID_PIPE.get()),
                    new ItemStack(ModItems.TRANSPARENT_FLUID_PIPE.get()),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
            );
            event.insertAfter(
                    new ItemStack(ModItems.TRANSPARENT_FLUID_PIPE.get()),
                    new ItemStack(ModItems.CLEAR_FLUID_PIPE.get()),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
            );
            event.insertAfter(
                    new ItemStack(ModItems.CLEAR_FLUID_PIPE.get()),
                    new ItemStack(ModItems.FROSTED_FLUID_PIPE.get()),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
            );
            ItemStack prev = new ItemStack(ModItems.FROSTED_FLUID_PIPE.get());
            for (var itemHolder : ModItems.COLORED_FROSTED_PIPES.values()) {
                ItemStack next = new ItemStack(itemHolder.get());
                event.insertAfter(prev, next, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                prev = next;
            }
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        java.util.List<net.minecraft.world.level.block.Block> blocks = new java.util.ArrayList<>();
        blocks.add(AllBlocks.FLUID_PIPE.get());
        blocks.add(AllBlocks.GLASS_FLUID_PIPE.get());
        blocks.add(AllBlocks.ENCASED_FLUID_PIPE.get());
        blocks.add(AllBlocks.MECHANICAL_PUMP.get());
        blocks.add(ModBlocks.TRANSPARENT_FLUID_PIPE.get());
        blocks.add(ModBlocks.CLEAR_FLUID_PIPE.get());
        blocks.add(ModBlocks.FROSTED_FLUID_PIPE.get());
        ModBlocks.COLORED_FROSTED_PIPES.values().forEach(holder -> blocks.add(holder.get()));
        event.registerBlock(
                Capabilities.ItemHandler.BLOCK,
                (level, pos, state, be, side) -> new PneumaticPipeItemHandler(level, pos, side),
                blocks.toArray(net.minecraft.world.level.block.Block[]::new)
        );
        LOGGER.info("[Pneumatics] Registered IItemHandler capability for Chutes, Funnels, and Hoppers on pneumatic pipes");
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        PneumaticNetworkManager.get().tickServer(event.getServer());
    }

    @SubscribeEvent
    public void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            PneumaticNetworkManager.get().ensureLoaded(serverLevel);
        }
    }

    @SubscribeEvent
    public void onLevelSave(LevelEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            PneumaticNetworkManager.get().onLevelSave(serverLevel);
        }
    }

    @SubscribeEvent
    public void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            PneumaticNetworkManager.get().onLevelUnload(serverLevel);
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            PneumaticNetworkManager.get().onLevelSave(level);
        }
    }

    @SubscribeEvent
    public void onChunkWatch(ChunkWatchEvent.Watch event) {
        PneumaticNetworkManager.get().onChunkWatch(event.getPlayer(), event.getPos(), event.getLevel());
    }
}
