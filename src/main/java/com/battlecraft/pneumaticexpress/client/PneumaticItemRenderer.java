package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.block.TransparentFluidPipeBlock;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

import java.util.Collection;

public class PneumaticItemRenderer {

    private static Quaternionf directionRotation(Direction dir) {
        if (dir == Direction.UP) {
            return new Quaternionf().rotationX(0.0f);
        }
        if (dir == Direction.DOWN) {
            return new Quaternionf().rotationX((float) Math.PI);
        }
        return new Quaternionf().rotationY((float) Math.toRadians(dir.toYRot()));
    }

    public static void renderAllItems(RenderLevelStageEvent event) {
        Collection<PneumaticItem> items = ClientPneumaticManager.get().getAllActiveItems();
        if (items.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null) return;

        ItemRenderer itemRenderer = mc.getItemRenderer();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 view = camera.getPosition();
        PoseStack ms = event.getPoseStack();
        float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        boolean renderedAny = false;

        for (PneumaticItem item : items) {
            if (item.getItemStack().isEmpty()) continue;

            Vec3 worldPos = item.getInterpolatedPosition(partialTicks);
            BlockPos renderPos = BlockPos.containing(worldPos);
            BlockState state = level.getBlockState(renderPos);
            BlockState pipeState = level.getBlockState(item.getCurrentPos());

            // Optimization: Only render items inside glass/transparent pipes or open air (entering/exiting)
            // Skip rendering inside opaque copper pipes, encased pipes, pumps, or solid blocks
            boolean visiblePipe = state.getBlock() instanceof GlassFluidPipeBlock
                    || state.getBlock() instanceof TransparentFluidPipeBlock
                    || pipeState.getBlock() instanceof GlassFluidPipeBlock
                    || pipeState.getBlock() instanceof TransparentFluidPipeBlock;
            if (!visiblePipe && !state.isAir()) {
                continue;
            }

            ms.pushPose();
            ms.translate(worldPos.x - view.x, worldPos.y - view.y, worldPos.z - view.z);

            // Smoothly interpolate pipe heading across straight runs and 90-degree corners
            float p = Mth.clamp(item.getPrevProgress() + (item.getProgress() - item.getPrevProgress()) * partialTicks, 0.0f, 1.0f);
            Direction prevDir = item.getPrevMovementDirection();
            Direction dir = item.getMovementDirection();
            if (prevDir == dir) {
                ms.mulPose(directionRotation(dir));
            } else {
                ms.mulPose(directionRotation(prevDir).slerp(directionRotation(dir), p));
            }

            // Continuous aerodynamic tumbling based on monotonic distance traveled
            float continuousDistance = item.getInterpolatedTravelDistance(partialTicks);

            // Unique phase offset per item UUID for realistic individual variation
            int seed = Math.abs(item.getId().hashCode() % 360);

            float spinZ = (continuousDistance * 360.0f * 0.40f) + seed;
            float spinX = (continuousDistance * 360.0f * 0.20f) + (seed * 0.5f);
            float spinY = (continuousDistance * 360.0f * 0.12f) + (seed * 0.25f);

            ms.mulPose(Axis.ZP.rotationDegrees(spinZ));
            ms.mulPose(Axis.XP.rotationDegrees(spinX));
            ms.mulPose(Axis.YP.rotationDegrees(spinY));

            // Scale to fit snug inside the pipe bore without clipping
            ms.scale(0.35f, 0.35f, 0.35f);

            int light = LevelRenderer.getLightColor(level, renderPos);
            renderedAny = true;

            itemRenderer.renderStatic(
                    item.getItemStack(),
                    ItemDisplayContext.FIXED,
                    light,
                    OverlayTexture.NO_OVERLAY,
                    ms,
                    buffer,
                    level,
                    0
            );

            ms.popPose();
        }

        if (renderedAny) {
            buffer.endBatch();
        }
    }
}
