package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.config.ModConfig;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import com.battlecraft.pneumaticexpress.particle.ModParticles;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ClientPneumaticManager {
    private static final ClientPneumaticManager INSTANCE = new ClientPneumaticManager();

    private final Map<UUID, PneumaticItem> activeItems = new ConcurrentHashMap<>();
    private final Map<BlockPos, List<PneumaticItem>> itemsByPos = new ConcurrentHashMap<>();
    private final Map<BlockPos, List<PipeAirflowData>> airflowsBySource = new ConcurrentHashMap<>();
    private final List<PipeAirflowData> allAirflows = new CopyOnWriteArrayList<>();
    private final Map<BlockPos, PipeAirflowData> airflowByPipePos = new ConcurrentHashMap<>();

    public static ClientPneumaticManager get() {
        return INSTANCE;
    }

    public void syncItem(PneumaticItem received) {
        PneumaticItem existing = activeItems.get(received.getId());
        if (existing != null) {
            existing.setItemStack(received.getItemStack());
            existing.setSpeed(received.getSpeed());
            existing.setPrevMovementDirection(received.getPrevMovementDirection());
            existing.setMovementDirection(received.getMovementDirection());
            if (!existing.getCurrentPos().equals(received.getCurrentPos())) {
                BlockPos expectedNext = existing.getCurrentPos().relative(received.getPrevMovementDirection());
                if (expectedNext.equals(received.getCurrentPos()) && existing.getProgress() > 0.5f) {
                    existing.setPrevProgress(existing.getProgress() - 1.0f);
                } else {
                    existing.setPrevProgress(received.getPrevProgress());
                    existing.setTravelDistance(received.getTravelDistance());
                    existing.setPrevTravelDistance(received.getTravelDistance());
                }
                existing.setCurrentPos(received.getCurrentPos());
                existing.setProgress(received.getProgress());
            } else {
                if (received.getSpeed() <= 0.0f
                        || received.getProgress() >= 0.98f
                        || Math.abs(existing.getProgress() - received.getProgress()) > 0.2f) {
                    existing.setProgress(received.getProgress());
                    existing.setPrevProgress(received.getPrevProgress());
                }
            }
        } else {
            activeItems.put(received.getId(), received);
        }
        rebuildPosIndex();
    }

    public void removeItem(UUID id) {
        activeItems.remove(id);
        rebuildPosIndex();
    }

    public void onChunkUnload(ChunkPos chunkPos) {
        boolean removed = activeItems.values().removeIf(item -> new ChunkPos(item.getCurrentPos()).equals(chunkPos));
        if (removed) {
            rebuildPosIndex();
        }
    }

    public void clear() {
        activeItems.clear();
        itemsByPos.clear();
        airflowsBySource.clear();
        allAirflows.clear();
        airflowByPipePos.clear();
    }

    public void syncAirflows(BlockPos sourcePos, List<PipeAirflowData> airflows) {
        if (airflows.isEmpty()) {
            airflowsBySource.remove(sourcePos);
        } else {
            airflowsBySource.put(sourcePos, airflows);
        }
        rebuildAirflowIndex();
    }

    private void rebuildAirflowIndex() {
        List<PipeAirflowData> all = new ArrayList<>();
        Map<BlockPos, PipeAirflowData> index = new HashMap<>();
        for (List<PipeAirflowData> list : airflowsBySource.values()) {
            for (PipeAirflowData flow : list) {
                all.add(flow);
                index.put(flow.pos(), flow);
            }
        }
        allAirflows.clear();
        allAirflows.addAll(all);

        airflowByPipePos.clear();
        airflowByPipePos.putAll(index);
    }

    public List<PneumaticItem> getItemsAt(BlockPos pos) {
        return itemsByPos.getOrDefault(pos, Collections.emptyList());
    }

    public PipeAirflowData getAirflowAt(BlockPos pos) {
        return airflowByPipePos.get(pos);
    }

    public Collection<PneumaticItem> getAllActiveItems() {
        return activeItems.values();
    }

    public void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) {
            return;
        }

        // 1. Tick active items
        Iterator<PneumaticItem> iterator = activeItems.values().iterator();
        while (iterator.hasNext()) {
            PneumaticItem item = iterator.next();
            if (item.getProgress() < 0.99f) {
                item.tick();
                if (item.getProgress() > 0.99f) {
                    item.setProgress(0.99f);
                }
            } else {
                item.setPrevProgress(0.99f);
                item.setPrevTravelDistance(item.getTravelDistance());
            }
        }
        rebuildPosIndex();

        // 2. Spawn air flow particles at open pipe ends and in debug mode
        ClientLevel level = mc.level;
        RandomSource rand = level.random;
        boolean debugParticlesEnabled = ModConfig.CLIENT.debugPipeAirflowParticles.get();

        for (PipeAirflowData flow : allAirflows) {
            if (flow.isInternalPipe()) {
                if (debugParticlesEnabled && rand.nextFloat() < 0.20f) {
                    Vec3 center = Vec3.atCenterOf(flow.pos());
                    double force = Math.max(0.06, flow.speed() * 0.10);
                    Direction dir = flow.flowDirection();
                    level.addParticle(
                            ModParticles.PIPE_AIR_FLOW.get(),
                            center.x + (rand.nextDouble() - 0.5) * 0.15,
                            center.y + (rand.nextDouble() - 0.5) * 0.15,
                            center.z + (rand.nextDouble() - 0.5) * 0.15,
                            dir.getStepX() * force,
                            dir.getStepY() * force,
                            dir.getStepZ() * force
                    );
                }
            } else {
                // Open nozzle / terminal
                Vec3 nozzle = Vec3.atCenterOf(flow.pos()).add(
                        flow.openFace().getStepX() * 0.52,
                        flow.openFace().getStepY() * 0.52,
                        flow.openFace().getStepZ() * 0.52
                );

                if (flow.isOutlet()) {
                    if (rand.nextFloat() < 0.35f) {
                        double spread = 0.04;
                        level.addParticle(
                                ModParticles.PIPE_AIR_FLOW.get(),
                                nozzle.x + (rand.nextDouble() - 0.5) * 0.25,
                                nozzle.y + (rand.nextDouble() - 0.5) * 0.25,
                                nozzle.z + (rand.nextDouble() - 0.5) * 0.25,
                                flow.flowDirection().getStepX() * (0.08 + rand.nextDouble() * 0.08) + (rand.nextDouble() - 0.5) * spread,
                                flow.flowDirection().getStepY() * (0.08 + rand.nextDouble() * 0.08) + (rand.nextDouble() - 0.5) * spread,
                                flow.flowDirection().getStepZ() * (0.08 + rand.nextDouble() * 0.08) + (rand.nextDouble() - 0.5) * spread
                        );
                    }
                } else {
                    // Intake suction vortex particles
                    if (rand.nextFloat() < 0.45f) {
                        Vec3 spawn = nozzle.add(
                                flow.openFace().getStepX() * 0.6 + (rand.nextDouble() - 0.5) * 0.3,
                                flow.openFace().getStepY() * 0.6 + (rand.nextDouble() - 0.5) * 0.3,
                                flow.openFace().getStepZ() * 0.6 + (rand.nextDouble() - 0.5) * 0.3
                        );
                        Vec3 vel = nozzle.subtract(spawn).normalize().scale(0.08);
                        level.addParticle(
                                ModParticles.PIPE_AIR_SUCTION.get(),
                                spawn.x, spawn.y, spawn.z,
                                vel.x, vel.y, vel.z
                        );
                    }
                }
            }
        }
    }

    private void rebuildPosIndex() {
        Map<BlockPos, List<PneumaticItem>> newIndex = new HashMap<>();
        for (PneumaticItem item : activeItems.values()) {
            newIndex.computeIfAbsent(item.getCurrentPos(), k -> new ArrayList<>()).add(item);
        }
        itemsByPos.clear();
        itemsByPos.putAll(newIndex);
    }
}
