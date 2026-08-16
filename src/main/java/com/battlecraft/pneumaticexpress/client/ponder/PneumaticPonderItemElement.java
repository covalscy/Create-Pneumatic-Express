package com.battlecraft.pneumaticexpress.client.ponder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PneumaticPonderItemElement extends PonderElementBase implements PonderSceneElement {
    private final ItemStack stack;
    private final List<Vec3> waypoints;
    private final float totalTicks;
    private float currentTick = 0;
    private boolean alive = true;

    public PneumaticPonderItemElement(ItemStack stack, List<Vec3> waypoints, float totalTicks) {
        this.stack = stack;
        this.waypoints = waypoints;
        this.totalTicks = totalTicks;
    }

    public boolean isAlive() {
        return alive;
    }

    @Override
    public void tick(PonderScene scene) {
        if (!alive) return;
        currentTick += 1.0f;
        if (currentTick >= totalTicks) {
            alive = false;
        }
    }

    @Override
    public void renderFirst(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float pt) {
    }

    @Override
    public void renderLayer(PonderLevel level, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float pt) {
    }

    @Override
    public void renderLast(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float pt) {
        if (!alive || waypoints.isEmpty() || !isVisible()) return;

        float progress = Math.min(1.0f, (currentTick + pt) / totalTicks);
        Vec3 pos = interpolateWaypoints(waypoints, progress);

        PoseStack ms = graphics.pose();
        ms.pushPose();
        ms.translate(pos.x, pos.y, pos.z);
        ms.scale(0.55f, 0.55f, 0.55f);

        float rotation = (currentTick + pt) * 8.0f;
        ms.mulPose(Axis.YP.rotationDegrees(rotation));
        ms.mulPose(Axis.XP.rotationDegrees(rotation * 0.7f));

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        BakedModel model = itemRenderer.getModel(stack, level, null, 0);
        itemRenderer.render(stack, ItemDisplayContext.FIXED, false, ms, buffer, 0xF000F0, 0, model);

        ms.popPose();
    }

    private Vec3 interpolateWaypoints(List<Vec3> points, float progress) {
        if (points.size() == 1) return points.get(0);
        float totalSegments = points.size() - 1;
        float segmentProgress = progress * totalSegments;
        int segIndex = Math.min((int) segmentProgress, points.size() - 2);
        float segT = segmentProgress - segIndex;

        Vec3 p0 = points.get(segIndex);
        Vec3 p1 = points.get(segIndex + 1);
        return new Vec3(
                Mth.lerp(segT, p0.x, p1.x),
                Mth.lerp(segT, p0.y, p1.y),
                Mth.lerp(segT, p0.z, p1.z)
        );
    }
}
