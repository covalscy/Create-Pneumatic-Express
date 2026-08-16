package com.battlecraft.pneumaticexpress;

import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import com.battlecraft.pneumaticexpress.transport.PneumaticPipeItemHandler;
import com.simibubi.create.AllBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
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

        ModSounds.register(modEventBus);
        com.battlecraft.pneumaticexpress.particle.ModParticles.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerCapabilities);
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

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(
                Capabilities.ItemHandler.BLOCK,
                (level, pos, state, be, side) -> new PneumaticPipeItemHandler(level, pos, side),
                AllBlocks.FLUID_PIPE.get(),
                AllBlocks.GLASS_FLUID_PIPE.get(),
                AllBlocks.ENCASED_FLUID_PIPE.get(),
                AllBlocks.MECHANICAL_PUMP.get()
        );
        LOGGER.info("[Pneumatics] Registered IItemHandler capability for Chutes, Funnels, and Hoppers on pneumatic pipes");
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        PneumaticNetworkManager.get().tickServer(event.getServer());
    }
}
