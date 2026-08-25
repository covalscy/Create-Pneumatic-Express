package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import java.util.Collection;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public class PneumaticItemRenderer {
    public static void renderAllItems(RenderLevelStageEvent event) {
        Collection<PneumaticItem> items = ClientPneumaticManager.get().getAllActiveItems();
        if (items.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        ItemRenderer itemRenderer = mc.getItemRenderer();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 view = camera.getPosition();
        PoseStack ms = event.getPoseStack();
        float partialTicks = event.getPartialTick();
        for (PneumaticItem item : items) {
            Vec3 worldPos;
            BlockPos currentPos;
            BlockState state;
            if (item.getItemStack().isEmpty() || !((state = level.getBlockState(currentPos = BlockPos.containing((Position)(worldPos = item.getInterpolatedPosition(partialTicks))))).getBlock() instanceof GlassFluidPipeBlock) && !state.isAir()) continue;
            ms.pushPose();
            ms.translate(worldPos.x - view.x, worldPos.y - view.y, worldPos.z - view.z);
            Direction dir = item.getMovementDirection();
            if (dir.getAxis() == Direction.Axis.Y) {
                ms.mulPose(Axis.XP.rotationDegrees(dir == Direction.UP ? 0.0f : 180.0f));
            } else {
                ms.mulPose(Axis.YP.rotationDegrees(dir.toYRot()));
            }
            float p = item.getPrevProgress() + (item.getProgress() - item.getPrevProgress()) * partialTicks;
            float continuousDistance = (float)(currentPos.getX() + currentPos.getY() + currentPos.getZ()) + p;
            int seed = Math.abs(item.getId().hashCode() % 360);
            float spinZ = continuousDistance * 360.0f * 0.4f + (float)seed;
            float spinX = continuousDistance * 360.0f * 0.2f + (float)seed * 0.5f;
            float spinY = continuousDistance * 360.0f * 0.12f + (float)seed * 0.25f;
            ms.mulPose(Axis.ZP.rotationDegrees(spinZ));
            ms.mulPose(Axis.XP.rotationDegrees(spinX));
            ms.mulPose(Axis.YP.rotationDegrees(spinY));
            ms.scale(0.35f, 0.35f, 0.35f);
            int light = LevelRenderer.getLightColor((BlockAndTintGetter)level, (BlockPos)currentPos);
            itemRenderer.renderStatic(item.getItemStack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ms, (MultiBufferSource)buffer, (Level)level, 0);
            ms.popPose();
        }
    }
}

