package com.battlecraft.pneumaticexpress.client;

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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.Collection;

public class PneumaticItemRenderer {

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

        for (PneumaticItem item : items) {
            if (item.getItemStack().isEmpty()) continue;

            Vec3 worldPos = item.getInterpolatedPosition(partialTicks);
            BlockPos currentPos = BlockPos.containing(worldPos);
            BlockState state = level.getBlockState(currentPos);

            // Optimization: Only render items inside glass pipes or open air (entering/exiting)
            // Skip rendering inside opaque copper pipes, encased pipes, pumps, or solid blocks
            if (!(state.getBlock() instanceof GlassFluidPipeBlock) && !state.isAir()) {
                continue;
            }

            ms.pushPose();
            ms.translate(worldPos.x - view.x, worldPos.y - view.y, worldPos.z - view.z);

            // Rotate according to pipe movement direction
            Direction dir = item.getMovementDirection();
            if (dir.getAxis() == Direction.Axis.Y) {
                ms.mulPose(Axis.XP.rotationDegrees(dir == Direction.UP ? 0 : 180));
            } else {
                ms.mulPose(Axis.YP.rotationDegrees(dir.toYRot()));
            }

            // Multi-axis gentle aerodynamic tumbling
            float p = item.getPrevProgress() + (item.getProgress() - item.getPrevProgress()) * partialTicks;
            float continuousDistance = currentPos.getX() + currentPos.getY() + currentPos.getZ() + p;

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

            int light = LevelRenderer.getLightColor(level, currentPos);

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
    }
}
