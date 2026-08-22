package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.client.ponder.PneumaticsPonderPlugin;
import com.battlecraft.pneumaticexpress.particle.ModParticles;
import com.battlecraft.pneumaticexpress.particle.PipeAirFlowParticle;
import com.battlecraft.pneumaticexpress.particle.PipeAirSuctionParticle;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class PneumaticsClient {

    public static void initClient(IEventBus modBus) {
        modBus.addListener(PneumaticsClient::registerParticleProviders);
        modBus.addListener(PneumaticsClient::onClientSetup);
    }

    private static void onClientSetup(final FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new PneumaticsPonderPlugin());
        CreatePneumaticExpress.LOGGER.info("[Pneumatics] Registered Pneumatics Ponder Plugin!");
    }

    private static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.PIPE_AIR_FLOW.get(), PipeAirFlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PIPE_AIR_SUCTION.get(), PipeAirSuctionParticle.Provider::new);
    }

    @EventBusSubscriber(modid = CreatePneumaticExpress.MOD_ID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                ClientPneumaticManager.get().clientTick();
            }
        }

        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                PneumaticItemRenderer.renderAllItems(event);
            }
        }
    }
}
