package com.battlecraft.pneumaticexpress.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.FluidRenderer;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.FluidRenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import java.util.function.Function;

/**
 * Renders flowing fluids (water, lava, etc.) inside all transparent, clear, frosted,
 * and colored frosted pneumatic/fluid pipes, including 90-degree bends and junctions.
 */
public class TransparentFluidPipeRenderer extends SafeBlockEntityRenderer<FluidPipeBlockEntity> {
    private static final float STREAM_RADIUS = 3.0f / 16.0f;

    public TransparentFluidPipeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(FluidPipeBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        FluidTransportBehaviour transport = be.getBehaviour(FluidTransportBehaviour.TYPE);
        if (transport == null) {
            return;
        }

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();

        PipeConnection.Flow[] flows = new PipeConnection.Flow[6];
        float[] values = new float[6];
        int activeCount = 0;
        boolean hasCenterFluid = false;
        FluidStack centerFluid = FluidStack.EMPTY;

        for (Direction side : Iterate.directions) {
            PipeConnection.Flow flow = transport.getFlow(side);
            if (flow == null || flow.fluid.isEmpty() || flow.progress == null) {
                continue;
            }
            float val = flow.progress.getValue(partialTicks);
            if (val <= 0.0f) {
                continue;
            }
            int idx = side.get3DDataValue();
            flows[idx] = flow;
            values[idx] = val;
            activeCount++;
            if (val >= 1.0f - 1e-4f || !flow.inbound) {
                hasCenterFluid = true;
                if (centerFluid.isEmpty()) {
                    centerFluid = flow.fluid;
                }
            }
        }

        if (activeCount == 0) {
            return;
        }

        boolean hasJunction = hasCenterFluid && hasNonCollinearFlows(flows);
        if (!hasJunction) {
            renderStraightOrAnimating(transport, level, pos, flows, values, ms, buffer, light);
            return;
        }

        renderJunctionFlows(transport, level, pos, flows, values, centerFluid, ms, buffer, light);
    }

    private static boolean hasNonCollinearFlows(PipeConnection.Flow[] flows) {
        Direction first = null;
        for (Direction d : Iterate.directions) {
            if (flows[d.get3DDataValue()] != null) {
                if (first == null) {
                    first = d;
                } else if (d != first.getOpposite()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void renderStraightOrAnimating(FluidTransportBehaviour transport, Level level, BlockPos pos,
                                                  PipeConnection.Flow[] flows, float[] values,
                                                  PoseStack ms, MultiBufferSource buffer, int light) {
        for (Direction side : Iterate.directions) {
            int idx = side.get3DDataValue();
            PipeConnection.Flow flow = flows[idx];
            if (flow == null) {
                continue;
            }
            float value = adjustEndpointValue(transport, level, pos, flows, side, values[idx], flow.inbound);
            FluidRenderer.renderFluidStream(flow.fluid, side, STREAM_RADIUS, value, flow.inbound, buffer, ms, light);
        }
    }

    private static void renderJunctionFlows(FluidTransportBehaviour transport, Level level, BlockPos pos,
                                            PipeConnection.Flow[] flows, float[] values, FluidStack centerFluid,
                                            PoseStack ms, MultiBufferSource buffer, int light) {
        VertexConsumer builder = FluidRenderHelper.getFluidBuilder(buffer);
        float cMin = 0.5f - STREAM_RADIUS;
        float cMax = 0.5f + STREAM_RADIUS;

        boolean[] armTouchesCore = new boolean[6];
        for (Direction side : Iterate.directions) {
            int idx = side.get3DDataValue();
            PipeConnection.Flow flow = flows[idx];
            if (flow == null) {
                continue;
            }
            float rawVal = values[idx];
            if ((flow.inbound && rawVal >= 1.0f - 1e-4f) || (!flow.inbound && rawVal > 2.0f * STREAM_RADIUS)) {
                armTouchesCore[idx] = true;
            }
        }

        // Draw seamless junction center cube [cMin..cMax]^3 on exposed (non-arm) faces only
        if (!centerFluid.isEmpty()) {
            FluidRenderAssets coreAssets = resolveAssets(centerFluid, light);
            for (Direction face : Iterate.directions) {
                if (armTouchesCore[face.get3DDataValue()]) {
                    continue;
                }
                float depth = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? cMax : cMin;
                FluidRenderHelper.renderStillTiledFace(
                        face, cMin, cMin, cMax, cMax, depth,
                        builder, ms, coreAssets.light, coreAssets.color, coreAssets.stillSprite
                );
            }
        }

        // Draw outer flowing arms cleanly outside [cMin..cMax]^3 so there is zero overlap seam
        for (Direction side : Iterate.directions) {
            int idx = side.get3DDataValue();
            PipeConnection.Flow flow = flows[idx];
            if (flow == null) {
                continue;
            }
            float value = adjustEndpointValue(transport, level, pos, flows, side, values[idx], flow.inbound);
            if (!flow.inbound && value <= 2.0f * STREAM_RADIUS) {
                continue;
            }

            float yTop;
            float yBottom;
            boolean drawCap;
            if (flow.inbound) {
                yTop = 1.0f;
                float reached = 1.0f - 0.5f * value;
                yBottom = Math.max(0.5f + STREAM_RADIUS, reached);
                drawCap = value < 1.0f - 2.0f * STREAM_RADIUS;
            } else {
                yTop = 0.5f - STREAM_RADIUS;
                yBottom = 0.5f - 0.5f * value;
                drawCap = value < 1.0f;
            }
            if (yTop - yBottom <= 1e-4f) {
                continue;
            }

            FluidRenderAssets assets = resolveAssets(flow.fluid, light);
            Direction flowDir = flow.inbound ? side.getOpposite() : side;

            ms.pushPose();
            TransformStack.of(ms)
                    .center()
                    .rotateYDegrees(AngleHelper.horizontalAngle(flowDir))
                    .rotateXDegrees(flowDir == Direction.UP ? 180.0f : flowDir == Direction.DOWN ? 0.0f : 270.0f)
                    .uncenter();
            ms.translate(0.5, 0.0, 0.5);

            for (int i = 0; i < 4; i++) {
                ms.pushPose();
                FluidRenderer.renderFlowingTiledFace(
                        Direction.SOUTH, -STREAM_RADIUS, yBottom, STREAM_RADIUS, yTop, STREAM_RADIUS,
                        builder, ms, assets.light, assets.color, assets.flowSprite
                );
                ms.popPose();
                TransformStack.of(ms).rotateYDegrees(90.0f);
            }
            if (drawCap) {
                FluidRenderHelper.renderStillTiledFace(
                        Direction.DOWN, -STREAM_RADIUS, -STREAM_RADIUS, STREAM_RADIUS, STREAM_RADIUS, yBottom,
                        builder, ms, assets.light, assets.color, assets.stillSprite
                );
            }
            ms.popPose();
        }
    }

    private static float adjustEndpointValue(FluidTransportBehaviour transport, Level level, BlockPos pos,
                                             PipeConnection.Flow[] flows, Direction side,
                                             float value, boolean inbound) {
        if (value != 1.0f) {
            return value;
        }
        if (inbound) {
            for (Direction other : Iterate.directions) {
                if (other != side && flows[other.get3DDataValue()] != null) {
                    return value;
                }
            }
            return value - 1e-6f;
        }
        if (level == null) {
            return value - 1e-6f;
        }
        FluidTransportBehaviour adjacent = BlockEntityBehaviour.get(
                level, pos.relative(side), FluidTransportBehaviour.TYPE);
        if (adjacent == null) {
            return value - 1e-6f;
        }
        PipeConnection.Flow other = adjacent.getFlow(side.getOpposite());
        if (other == null || (!other.inbound && !other.complete)) {
            return value - 1e-6f;
        }
        return value;
    }

    private static FluidRenderAssets resolveAssets(FluidStack fluidStack, int light) {
        Fluid fluid = fluidStack.getFluid();
        IClientFluidTypeExtensions clientFluid = IClientFluidTypeExtensions.of(fluid);
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        TextureAtlasSprite flowSprite = atlas.apply(clientFluid.getFlowingTexture(fluidStack));
        TextureAtlasSprite stillSprite = atlas.apply(clientFluid.getStillTexture(fluidStack));
        int color = clientFluid.getTintColor(fluidStack);
        int blockLight = Math.max((light >> 4) & 15, fluid.getFluidType().getLightLevel(fluidStack));
        int finalLight = (light & 0xF00000) | (blockLight << 4);
        return new FluidRenderAssets(flowSprite, stillSprite, color, finalLight);
    }

    private record FluidRenderAssets(
            TextureAtlasSprite flowSprite,
            TextureAtlasSprite stillSprite,
            int color,
            int light
    ) {
    }
}
