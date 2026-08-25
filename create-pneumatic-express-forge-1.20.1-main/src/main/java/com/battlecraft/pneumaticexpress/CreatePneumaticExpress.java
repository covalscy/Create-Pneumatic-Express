package com.battlecraft.pneumaticexpress;

import com.battlecraft.pneumaticexpress.client.PneumaticsClient;
import com.battlecraft.pneumaticexpress.config.ModConfig;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.battlecraft.pneumaticexpress.particle.ModParticles;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import com.battlecraft.pneumaticexpress.transport.PneumaticPipeItemHandler;
import com.simibubi.create.AllBlocks;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CreatePneumaticExpress.MOD_ID)
public class CreatePneumaticExpress {
    public static final String MOD_ID = "create_pneumatic_express";
    public static final String MOD_NAME = "Create: Pneumatic Express";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);
    private static final ResourceLocation PIPE_ITEM_HANDLER = new ResourceLocation(MOD_ID, "pneumatic_pipe_item_handler");

    public CreatePneumaticExpress() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        LOGGER.info("Initializing {}", MOD_NAME);
        ModSounds.register(modEventBus);
        ModParticles.register(modEventBus);
        modEventBus.addListener(PneumaticPacketHandler::register);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            PneumaticsClient.initClient(modEventBus);
            ModLoadingContext.get().registerConfig(Type.CLIENT, ModConfig.CLIENT_SPEC);
        }
        MinecraftForge.EVENT_BUS.register(this);
    }

    /**
     * Forge 1.20.1 capability spike.  A bad type check or provider does not stop loading: the
     * mod loads normally but the pipe exposes no ITEM_HANDLER capability.  A linkage error in
     * this method would instead fail Forge event dispatch during block-entity construction.
     */
    @SubscribeEvent
    public void attachPipeCapability(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity pipe = event.getObject();
        Block block = pipe.getBlockState().getBlock();
        if (block != AllBlocks.FLUID_PIPE.get()
            && block != AllBlocks.GLASS_FLUID_PIPE.get()
            && block != AllBlocks.ENCASED_FLUID_PIPE.get()
            && block != AllBlocks.MECHANICAL_PUMP.get()) return;

        Map<Direction, LazyOptional<IItemHandler>> sided = new EnumMap<>(Direction.class);
        LazyOptional<IItemHandler> unsided = LazyOptional.of(
            () -> new PneumaticPipeItemHandler(pipe.getLevel(), pipe.getBlockPos(), null));
        event.addCapability(PIPE_ITEM_HANDLER, new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
                if (capability != ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
                LazyOptional<IItemHandler> handler = side == null ? unsided : sided.computeIfAbsent(side,
                    queriedSide -> LazyOptional.of(() -> new PneumaticPipeItemHandler(
                        pipe.getLevel(), pipe.getBlockPos(), queriedSide)));
                return handler.cast();
            }
        });
        event.addListener(() -> {
            unsided.invalidate();
            sided.values().forEach(LazyOptional::invalidate);
        });
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PneumaticNetworkManager.get().tickServer(event.getServer());
        }
    }
}
