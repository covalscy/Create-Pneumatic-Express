package com.battlecraft.pneumaticexpress.client.ponder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Smoothly animated pneumatic item element for Ponder previews with Bezier corner smoothing,
 * arc-length constant-speed travel, and early-buffer depth/translucency ordering.
 */
public class PneumaticPonderItemElement extends PonderElementBase implements PonderSceneElement {
    private static final float BASE_SCALE = 0.36f;
    private static final double CORNER_BEVEL = 0.42;
    private static final int CORNER_SUBDIVISIONS = 10;

    private final ItemStack stack;
    private final List<Vec3> sampledPoints;
    private final float[] cumulativeDistances;
    private final float totalLength;
    private final float totalTicks;

    private float delayTicks = 0f;
    private boolean fadeIn = true;
    private boolean fadeOut = true;
    private float currentTick = 0f;
    private boolean alive = true;

    public PneumaticPonderItemElement(ItemStack stack, List<Vec3> waypoints, float totalTicks) {
        this.stack = stack;
        this.totalTicks = Math.max(1f, totalTicks);
        this.sampledPoints = buildSmoothPath(waypoints);
        this.cumulativeDistances = computeCumulativeDistances(this.sampledPoints);
        this.totalLength = cumulativeDistances.length == 0 ? 0f : cumulativeDistances[cumulativeDistances.length - 1];
    }

    public PneumaticPonderItemElement delay(float ticks) {
        this.delayTicks = Math.max(0f, ticks);
        this.currentTick = -this.delayTicks;
        return this;
    }

    public PneumaticPonderItemElement fadeScale(boolean fadeIn, boolean fadeOut) {
        this.fadeIn = fadeIn;
        this.fadeOut = fadeOut;
        return this;
    }

    public boolean isAlive() {
        return alive;
    }

    @Override
    public void tick(PonderScene scene) {
        if (!alive) {
            return;
        }
        currentTick += 1.0f;
        if (currentTick >= totalTicks) {
            alive = false;
        }
    }

    @Override
    public void renderFirst(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float pt) {
        if (!alive || sampledPoints.isEmpty() || !isVisible()) {
            return;
        }
        float time = currentTick + pt;
        if (time < 0f || time > totalTicks) {
            return;
        }

        float progress = Mth.clamp(time / totalTicks, 0.0f, 1.0f);
        float distance = progress * totalLength;
        Vec3 pos = sampleAtDistance(distance);

        float scaleFactor = 1.0f;
        if (fadeIn && progress < 0.10f) {
            scaleFactor = Mth.lerp(progress / 0.10f, 0.2f, 1.0f);
        }
        if (fadeOut && progress > 0.88f) {
            scaleFactor = Math.min(scaleFactor, Mth.lerp((1.0f - progress) / 0.12f, 0.15f, 1.0f));
        }

        PoseStack ms = graphics.pose();
        ms.pushPose();
        ms.translate(pos.x, pos.y, pos.z);
        float scale = BASE_SCALE * scaleFactor;
        ms.scale(scale, scale, scale);

        // Continuous multi-axis tumbling tied smoothly to distance traveled
        float spinAngle = distance * 135.0f + (Math.abs(stack.getItem().hashCode()) % 360);
        ms.mulPose(Axis.YP.rotationDegrees(spinAngle));
        ms.mulPose(Axis.XP.rotationDegrees(spinAngle * 0.65f));
        ms.mulPose(Axis.ZP.rotationDegrees(spinAngle * 0.35f));

        MultiBufferSource itemBuffer = buffer instanceof SuperRenderTypeBuffer srb
                ? srb::getEarlyBuffer
                : buffer;

        int light = LevelRenderer.getLightColor(level, BlockPos.containing(pos));
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        BakedModel model = itemRenderer.getModel(stack, level, null, 0);
        itemRenderer.render(
                stack,
                ItemDisplayContext.FIXED,
                false,
                ms,
                itemBuffer,
                light,
                OverlayTexture.NO_OVERLAY,
                model
        );

        ms.popPose();
    }

    @Override
    public void renderLayer(PonderLevel level, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float pt) {
    }

    @Override
    public void renderLast(PonderLevel level, MultiBufferSource buffer, GuiGraphics graphics, float pt) {
    }

    private Vec3 sampleAtDistance(float targetDist) {
        int count = sampledPoints.size();
        if (count == 1 || totalLength <= 1e-5f) {
            return sampledPoints.get(0);
        }
        for (int i = 1; i < count; i++) {
            float d1 = cumulativeDistances[i];
            if (targetDist <= d1 || i == count - 1) {
                float d0 = cumulativeDistances[i - 1];
                float segLen = d1 - d0;
                float t = segLen > 1e-5f ? Mth.clamp((targetDist - d0) / segLen, 0.0f, 1.0f) : 0.0f;
                return sampledPoints.get(i - 1).lerp(sampledPoints.get(i), t);
            }
        }
        return sampledPoints.get(count - 1);
    }

    private static List<Vec3> buildSmoothPath(List<Vec3> waypoints) {
        List<Vec3> out = new ArrayList<>();
        if (waypoints == null || waypoints.isEmpty()) {
            return out;
        }
        if (waypoints.size() <= 2) {
            out.addAll(waypoints);
            return out;
        }

        out.add(waypoints.get(0));
        for (int i = 1; i < waypoints.size() - 1; i++) {
            Vec3 prev = waypoints.get(i - 1);
            Vec3 corner = waypoints.get(i);
            Vec3 next = waypoints.get(i + 1);

            Vec3 inVec = corner.subtract(prev);
            Vec3 outVec = next.subtract(corner);
            double inLen = inVec.length();
            double outLen = outVec.length();
            if (inLen < 1e-4 || outLen < 1e-4) {
                out.add(corner);
                continue;
            }

            Vec3 inDir = inVec.scale(1.0 / inLen);
            Vec3 outDir = outVec.scale(1.0 / outLen);
            // Skip rounding if collinear
            if (inDir.dot(outDir) > 0.995) {
                out.add(corner);
                continue;
            }

            double bevel = Math.min(CORNER_BEVEL, Math.min(inLen, outLen) * 0.45);
            Vec3 entry = corner.subtract(inDir.scale(bevel));
            Vec3 exit = corner.add(outDir.scale(bevel));

            for (int step = 0; step <= CORNER_SUBDIVISIONS; step++) {
                double t = step / (double) CORNER_SUBDIVISIONS;
                double omt = 1.0 - t;
                Vec3 pt = entry.scale(omt * omt)
                        .add(corner.scale(2.0 * omt * t))
                        .add(exit.scale(t * t));
                out.add(pt);
            }
        }
        out.add(waypoints.get(waypoints.size() - 1));
        return out;
    }

    private static float[] computeCumulativeDistances(List<Vec3> points) {
        float[] dists = new float[points.size()];
        float acc = 0f;
        for (int i = 1; i < points.size(); i++) {
            acc += (float) points.get(i).distanceTo(points.get(i - 1));
            dists[i] = acc;
        }
        return dists;
    }
}
