package com.monsieur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MonsieurMemory extends SavedData {
    public static class PlayerRecord {
        public int points = 0;
        public BlockPos homePos = null;
        public BlockPos villagePos = null;
        public BlockPos cavePos = null;
        public BlockPos favoriteSpot = null;

        public int caveTicks = 0;
        public int villageTicks = 0;
        public int homeTicks = 0;

        public boolean savedMonsieur = false;
        public int timesAttackedMonsieur = 0;
        public int giftsGivenToMonsieur = 0;
        public String rememberedFlowerId = "";
        public long lastSeenDay = -1;
        public int timesFled = 0;
    }

    private final Map<UUID, PlayerRecord> records = new HashMap<>();

    public PlayerRecord getOrCreate(UUID uuid) {
        return records.computeIfAbsent(uuid, k -> new PlayerRecord());
    }

    public static MonsieurMemory get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(MonsieurMemory::new, MonsieurMemory::load, null),
                "monsieur_memory"
        );
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag playersTag = new CompoundTag();
        for (Map.Entry<UUID, PlayerRecord> entry : records.entrySet()) {
            PlayerRecord r = entry.getValue();
            CompoundTag pt = new CompoundTag();
            pt.putInt("Points", r.points);
            if (r.homePos != null) pt.putLong("HomePos", r.homePos.asLong());
            if (r.villagePos != null) pt.putLong("VillagePos", r.villagePos.asLong());
            if (r.cavePos != null) pt.putLong("CavePos", r.cavePos.asLong());
            if (r.favoriteSpot != null) pt.putLong("FavSpot", r.favoriteSpot.asLong());

            pt.putInt("CaveTicks", r.caveTicks);
            pt.putInt("VillageTicks", r.villageTicks);
            pt.putInt("HomeTicks", r.homeTicks);

            pt.putBoolean("SavedMonsieur", r.savedMonsieur);
            pt.putInt("TimesAttacked", r.timesAttackedMonsieur);
            pt.putInt("GiftsGiven", r.giftsGivenToMonsieur);
            pt.putString("RememberedFlower", r.rememberedFlowerId);
            pt.putLong("LastSeenDay", r.lastSeenDay);
            pt.putInt("TimesFled", r.timesFled);

            playersTag.put(entry.getKey().toString(), pt);
        }
        tag.put("Players", playersTag);
        return tag;
    }

    public static MonsieurMemory load(CompoundTag tag, HolderLookup.Provider registries) {
        MonsieurMemory mem = new MonsieurMemory();
        if (tag.contains("Players")) {
            CompoundTag playersTag = tag.getCompound("Players");
            for (String key : playersTag.getAllKeys()) {
                try {
                    UUID uuid = UUID.fromString(key);
                    CompoundTag pt = playersTag.getCompound(key);
                    PlayerRecord r = new PlayerRecord();
                    r.points = pt.getInt("Points");
                    if (pt.contains("HomePos")) r.homePos = BlockPos.of(pt.getLong("HomePos"));
                    if (pt.contains("VillagePos")) r.villagePos = BlockPos.of(pt.getLong("VillagePos"));
                    if (pt.contains("CavePos")) r.cavePos = BlockPos.of(pt.getLong("CavePos"));
                    if (pt.contains("FavSpot")) r.favoriteSpot = BlockPos.of(pt.getLong("FavSpot"));

                    r.caveTicks = pt.getInt("CaveTicks");
                    r.villageTicks = pt.getInt("VillageTicks");
                    r.homeTicks = pt.getInt("HomeTicks");

                    r.savedMonsieur = pt.getBoolean("SavedMonsieur");
                    r.timesAttackedMonsieur = pt.getInt("TimesAttacked");
                    r.giftsGivenToMonsieur = pt.getInt("GiftsGiven");
                    r.rememberedFlowerId = pt.getString("RememberedFlower");
                    r.lastSeenDay = pt.getLong("LastSeenDay");
                    r.timesFled = pt.getInt("TimesFled");

                    mem.records.put(uuid, r);
                } catch (Exception ignored) {
                }
            }
        }
        return mem;
    }
}
