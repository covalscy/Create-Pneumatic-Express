package com.battlecraft.pneumaticexpress;

import com.battlecraft.pneumaticexpress.client.PneumaticsClient;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.battlecraft.pneumaticexpress.particle.ModParticles;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import com.battlecraft.pneumaticexpress.transport.PneumaticPipeItemHandler;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;

@Mod(CreatePneumaticExpress.MOD_ID)
public class CreatePneumaticExpress {
    public static final String MOD_ID = "create_pneumatic_express";
    public static final String MOD_NAME = "Create: Pneumatic Express";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public CreatePneumaticExpress() {
        LOGGER.info("Initializing {}", MOD_NAME);

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModSounds.register(modEventBus);
        ModParticles.register(modEventBus);
        modEventBus.addListener(this::commonSetup);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            PneumaticsClient.initClient(modEventBus);
            ModLoadingContext.get().registerConfig(
                    ModConfig.Type.CLIENT,
                    com.battlecraft.pneumaticexpress.config.ModConfig.CLIENT_SPEC
            );
        });

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PneumaticPacketHandler::register);
        LOGGER.info("{} common setup complete.", MOD_NAME);
    }

    @SubscribeEvent
    public void onAttachCapabilities(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity be = event.getObject();
        if (be instanceof FluidPipeBlockEntity || be instanceof StraightPipeBlockEntity || be instanceof PumpBlockEntity
                || be instanceof SmartFluidPipeBlockEntity || be instanceof FluidValveBlockEntity) {
            event.addCapability(new ResourceLocation(MOD_ID, "pipe_item_handler"), new ICapabilityProvider() {
                private final Map<Direction, LazyOptional<IItemHandler>> handlers = new EnumMap<>(Direction.class);

                @NotNull
                @Override
                public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
                    if (cap == ForgeCapabilities.ITEM_HANDLER) {
                        Direction nonNullSide = side != null ? side : Direction.UP;
                        return handlers.computeIfAbsent(nonNullSide, s -> LazyOptional.of(() -> new PneumaticPipeItemHandler(be.getLevel(), be.getBlockPos(), s))).cast();
                    }
                    return LazyOptional.empty();
                }
            });
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            if (ServerLifecycleHooks.getCurrentServer() != null) {
                PneumaticNetworkManager.get().tickServer(ServerLifecycleHooks.getCurrentServer());
            }
        }
    }
}
