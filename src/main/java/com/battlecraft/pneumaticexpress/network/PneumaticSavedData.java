package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persists in-transit pneumatic pipe items per dimension across world saves and server restarts.
 */
public class PneumaticSavedData extends SavedData {
    public static final String DATA_NAME = "create_pneumatic_express_networks";

    private static final String TAG_NETWORKS = "Networks";
    private static final String TAG_SOURCE_POS = "SourcePos";
    private static final String TAG_ITEMS = "Items";

    private final Map<BlockPos, List<PneumaticItem>> persistedNetworks = new HashMap<>();
    private ResourceKey<Level> boundDimension;

    public static Factory<PneumaticSavedData> factory() {
        return new Factory<>(PneumaticSavedData::new, PneumaticSavedData::load);
    }

    public static PneumaticSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PneumaticSavedData data = new PneumaticSavedData();
        ListTag networkList = tag.getList(TAG_NETWORKS, Tag.TAG_COMPOUND);
        for (int i = 0; i < networkList.size(); i++) {
            CompoundTag netTag = networkList.getCompound(i);
            BlockPos sourcePos = BlockPos.of(netTag.getLong(TAG_SOURCE_POS));
            ListTag itemList = netTag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
            List<PneumaticItem> items = new ArrayList<>(itemList.size());
            for (int j = 0; j < itemList.size(); j++) {
                PneumaticItem item = PneumaticItem.deserializeNBT(itemList.getCompound(j), registries);
                if (!item.getItemStack().isEmpty()) {
                    items.add(item);
                }
            }
            if (!items.isEmpty()) {
                data.persistedNetworks.put(sourcePos, items);
            }
        }
        return data;
    }

    public void bindDimension(ResourceKey<Level> dimension) {
        this.boundDimension = dimension;
    }

    public Map<BlockPos, List<PneumaticItem>> getPersistedNetworks() {
        return persistedNetworks;
    }

    public void updateSnapshot(Map<BlockPos, PneumaticNetwork> liveNetworks) {
        persistedNetworks.clear();
        for (Map.Entry<BlockPos, PneumaticNetwork> entry : liveNetworks.entrySet()) {
            List<PneumaticItem> items = entry.getValue().snapshotAllItems();
            if (!items.isEmpty()) {
                persistedNetworks.put(entry.getKey(), items);
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Map<BlockPos, List<PneumaticItem>> source = persistedNetworks;
        if (boundDimension != null) {
            Map<BlockPos, PneumaticNetwork> live = PneumaticNetworkManager.get().getDimensionNetworksIfPresent(boundDimension);
            if (live != null) {
                updateSnapshot(live);
                source = persistedNetworks;
            }
        }

        ListTag networkList = new ListTag();
        for (Map.Entry<BlockPos, List<PneumaticItem>> entry : source.entrySet()) {
            List<PneumaticItem> items = entry.getValue();
            if (items.isEmpty()) {
                continue;
            }

            ListTag itemList = new ListTag();
            for (PneumaticItem item : items) {
                if (!item.getItemStack().isEmpty()) {
                    itemList.add(item.serializeNBT(registries));
                }
            }
            if (itemList.isEmpty()) {
                continue;
            }

            CompoundTag netTag = new CompoundTag();
            netTag.putLong(TAG_SOURCE_POS, entry.getKey().asLong());
            netTag.put(TAG_ITEMS, itemList);
            networkList.add(netTag);
        }

        tag.put(TAG_NETWORKS, networkList);
        return tag;
    }
}
