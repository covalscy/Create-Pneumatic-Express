package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.config.ModConfig;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import com.battlecraft.pneumaticexpress.particle.ModParticles;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class ClientPneumaticManager {
    private static final ClientPneumaticManager INSTANCE = new ClientPneumaticManager();
    private final Map<UUID, PneumaticItem> activeItems = new ConcurrentHashMap<UUID, PneumaticItem>();
    private final Map<BlockPos, List<PneumaticItem>> itemsByPos = new ConcurrentHashMap<BlockPos, List<PneumaticItem>>();
    private final Map<BlockPos, List<PipeAirflowData>> airflowsBySource = new ConcurrentHashMap<BlockPos, List<PipeAirflowData>>();
    private final List<PipeAirflowData> allAirflows = new CopyOnWriteArrayList<PipeAirflowData>();
    private final Map<BlockPos, PipeAirflowData> airflowByPipePos = new ConcurrentHashMap<BlockPos, PipeAirflowData>();

    public static ClientPneumaticManager get() {
        return INSTANCE;
    }

    public void syncItem(PneumaticItem received) {
        PneumaticItem existing = this.activeItems.get(received.getId());
        if (existing != null) {
            existing.setItemStack(received.getItemStack());
            existing.setSpeed(received.getSpeed());
            existing.setMovementDirection(received.getMovementDirection());
            if (!existing.getCurrentPos().equals((Object)received.getCurrentPos())) {
                existing.setCurrentPos(received.getCurrentPos());
                existing.setPrevProgress(received.getPrevProgress());
                existing.setProgress(received.getProgress());
            }
        } else {
            this.activeItems.put(received.getId(), received);
        }
        this.rebuildPosIndex();
    }

    public void removeItem(UUID id) {
        this.activeItems.remove(id);
        this.rebuildPosIndex();
    }

    public void syncAirflows(BlockPos sourcePos, List<PipeAirflowData> airflows) {
        if (airflows.isEmpty()) {
            this.airflowsBySource.remove(sourcePos);
        } else {
            this.airflowsBySource.put(sourcePos, airflows);
        }
        this.rebuildAirflowIndex();
    }

    private void rebuildAirflowIndex() {
        ArrayList<PipeAirflowData> all = new ArrayList<PipeAirflowData>();
        HashMap<BlockPos, PipeAirflowData> index = new HashMap<BlockPos, PipeAirflowData>();
        for (List<PipeAirflowData> list : this.airflowsBySource.values()) {
            for (PipeAirflowData flow : list) {
                all.add(flow);
                index.put(flow.pos(), flow);
            }
        }
        this.allAirflows.clear();
        this.allAirflows.addAll(all);
        this.airflowByPipePos.clear();
        this.airflowByPipePos.putAll(index);
    }

    public List<PneumaticItem> getItemsAt(BlockPos pos) {
        return this.itemsByPos.getOrDefault(pos, Collections.emptyList());
    }

    public PipeAirflowData getAirflowAt(BlockPos pos) {
        return this.airflowByPipePos.get(pos);
    }

    public Collection<PneumaticItem> getAllActiveItems() {
        return this.activeItems.values();
    }

    public void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) {
            return;
        }
        Iterator<PneumaticItem> iterator = this.activeItems.values().iterator();
        while (iterator.hasNext()) {
            PneumaticItem item = iterator.next();
            item.tick();
            if (!(item.getProgress() > 1.3f)) continue;
            iterator.remove();
        }
        this.rebuildPosIndex();
        ClientLevel level = mc.level;
        RandomSource rand = level.random;
        boolean debugParticlesEnabled = (Boolean)ModConfig.CLIENT.debugPipeAirflowParticles.get();
        for (PipeAirflowData flow : this.allAirflows) {
            if (flow.isInternalPipe()) {
                if (!debugParticlesEnabled || !(rand.nextFloat() < 0.2f)) continue;
                Vec3 center = Vec3.atCenterOf((Vec3i)flow.pos());
                double force = Math.max(0.06, (double)flow.speed() * 0.1);
                Direction dir = flow.flowDirection();
                level.addParticle((ParticleOptions)ModParticles.PIPE_AIR_FLOW.get(), center.x + (rand.nextDouble() - 0.5) * 0.15, center.y + (rand.nextDouble() - 0.5) * 0.15, center.z + (rand.nextDouble() - 0.5) * 0.15, (double)dir.getStepX() * force, (double)dir.getStepY() * force, (double)dir.getStepZ() * force);
                continue;
            }
            Vec3 nozzle = Vec3.atCenterOf((Vec3i)flow.pos()).add((double)flow.openFace().getStepX() * 0.52, (double)flow.openFace().getStepY() * 0.52, (double)flow.openFace().getStepZ() * 0.52);
            if (flow.isOutlet()) {
                if (!(rand.nextFloat() < 0.35f)) continue;
                double spread = 0.04;
                level.addParticle((ParticleOptions)ModParticles.PIPE_AIR_FLOW.get(), nozzle.x + (rand.nextDouble() - 0.5) * 0.25, nozzle.y + (rand.nextDouble() - 0.5) * 0.25, nozzle.z + (rand.nextDouble() - 0.5) * 0.25, (double)flow.flowDirection().getStepX() * (0.08 + rand.nextDouble() * 0.08) + (rand.nextDouble() - 0.5) * spread, (double)flow.flowDirection().getStepY() * (0.08 + rand.nextDouble() * 0.08) + (rand.nextDouble() - 0.5) * spread, (double)flow.flowDirection().getStepZ() * (0.08 + rand.nextDouble() * 0.08) + (rand.nextDouble() - 0.5) * spread);
                continue;
            }
            if (!(rand.nextFloat() < 0.45f)) continue;
            Vec3 spawn = nozzle.add((double)flow.openFace().getStepX() * 0.6 + (rand.nextDouble() - 0.5) * 0.3, (double)flow.openFace().getStepY() * 0.6 + (rand.nextDouble() - 0.5) * 0.3, (double)flow.openFace().getStepZ() * 0.6 + (rand.nextDouble() - 0.5) * 0.3);
            Vec3 vel = nozzle.subtract(spawn).normalize().scale(0.08);
            level.addParticle((ParticleOptions)ModParticles.PIPE_AIR_SUCTION.get(), spawn.x, spawn.y, spawn.z, vel.x, vel.y, vel.z);
        }
    }

    private void rebuildPosIndex() {
        HashMap<BlockPos, List<PneumaticItem>> newIndex = new HashMap<>();
        for (PneumaticItem item : this.activeItems.values()) {
            newIndex.computeIfAbsent(item.getCurrentPos(), k -> new ArrayList<PneumaticItem>()).add(item);
        }
        this.itemsByPos.clear();
        this.itemsByPos.putAll(newIndex);
    }
}

