package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.client.ponder.PneumaticsPonderPlugin;
import com.battlecraft.pneumaticexpress.particle.ModParticles;
import com.battlecraft.pneumaticexpress.particle.PipeAirFlowParticle;
import com.battlecraft.pneumaticexpress.particle.PipeAirSuctionParticle;
import com.battlecraft.pneumaticexpress.registry.ModBlockEntities;
import com.battlecraft.pneumaticexpress.registry.ModBlocks;
import com.battlecraft.pneumaticexpress.registry.ModItems;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.HashMap;
import java.util.Map;

public class PneumaticsClient {

    public static void initClient(IEventBus modBus) {
        ModPartialModels.init();
        modBus.addListener(PneumaticsClient::registerParticleProviders);
        modBus.addListener(PneumaticsClient::registerBlockEntityRenderers);
        modBus.addListener(PneumaticsClient::registerBlockColors);
        modBus.addListener(PneumaticsClient::registerItemColors);
        modBus.addListener(PneumaticsClient::onClientSetup);
        modBus.addListener(PneumaticsClient::onModifyBakingResult);
    }

    private static void registerBlockEntityRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.TRANSPARENT_FLUID_PIPE.get(), TransparentFluidPipeRenderer::new);
    }

    private static void registerBlockColors(final RegisterColorHandlersEvent.Block event) {
        for (var entry : ModBlocks.COLORED_FROSTED_PIPES.entrySet()) {
            int color = 0xFF000000 | entry.getKey().getTextureDiffuseColor();
            event.register((state, level, pos, tintIndex) -> tintIndex == 0 ? color : -1, entry.getValue().get());
        }
    }

    private static void registerItemColors(final RegisterColorHandlersEvent.Item event) {
        for (var entry : ModItems.COLORED_FROSTED_PIPES.entrySet()) {
            int color = 0xFF000000 | entry.getKey().getTextureDiffuseColor();
            event.register((stack, tintIndex) -> tintIndex == 0 ? color : -1, entry.getValue().get());
        }
    }

    private static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.TRANSPARENT_FLUID_PIPE.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.CLEAR_FLUID_PIPE.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.FROSTED_FLUID_PIPE.get(), RenderType.translucent());
            for (var blockHolder : ModBlocks.COLORED_FROSTED_PIPES.values()) {
                ItemBlockRenderTypes.setRenderLayer(blockHolder.get(), RenderType.translucent());
            }
        });
        PonderIndex.addPlugin(new PneumaticsPonderPlugin());
        CreatePneumaticExpress.LOGGER.info("[Pneumatics] Registered Pneumatics Ponder Plugin!");
    }

    private static void onModifyBakingResult(final ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, ModPartialModels.PipeModelSet> pipeModels = new HashMap<>();
        pipeModels.put(ModBlocks.TRANSPARENT_FLUID_PIPE.getId(), ModPartialModels.TRANSPARENT_PIPE);
        pipeModels.put(ModBlocks.CLEAR_FLUID_PIPE.getId(), ModPartialModels.CLEAR_PIPE);
        pipeModels.put(ModBlocks.FROSTED_FLUID_PIPE.getId(), ModPartialModels.FROSTED_PIPE);
        for (var blockHolder : ModBlocks.COLORED_FROSTED_PIPES.values()) {
            pipeModels.put(blockHolder.getId(), ModPartialModels.TINTED_FROSTED_PIPE);
        }
        for (Map.Entry<ModelResourceLocation, BakedModel> entry : event.getModels().entrySet()) {
            ModelResourceLocation key = entry.getKey();
            if (ModelResourceLocation.INVENTORY_VARIANT.equals(key.variant())) {
                continue;
            }
            ModPartialModels.PipeModelSet modelSet = pipeModels.get(key.id());
            if (modelSet != null) {
                entry.setValue(new TransparentPipeAttachmentModel(entry.getValue(), modelSet));
            }
        }
    }

    private static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.PIPE_AIR_FLOW.get(), PipeAirFlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PIPE_AIR_SUCTION.get(), PipeAirSuctionParticle.Provider::new);
    }

    @EventBusSubscriber(modid = CreatePneumaticExpress.MOD_ID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            ClientPneumaticManager.get().clientTick();
        }

        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
                PneumaticItemRenderer.renderAllItems(event);
            }
        }

        @SubscribeEvent
        public static void onClientChunkUnload(ChunkEvent.Unload event) {
            if (event.getLevel().isClientSide()) {
                ClientPneumaticManager.get().onChunkUnload(event.getChunk().getPos());
            }
        }

        @SubscribeEvent
        public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientPneumaticManager.get().clear();
        }

        @SubscribeEvent
        public static void onClientClone(ClientPlayerNetworkEvent.Clone event) {
            ClientPneumaticManager.get().clear();
        }
    }
}
