package com.monsieur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class MonsieurMemory extends SavedData {
    private int affection = 0;
    private int playerAttackCount = 0;
    private String rememberedGift = "";
    private BlockPos homePos = null;
    private BlockPos cavePos = null;
    private BlockPos villagePos = null;
    private BlockPos favoritePos = null;

    public static MonsieurMemory get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new Factory<>(MonsieurMemory::new, MonsieurMemory::load, null),
                "monsieur_memory"
        );
    }

    public static MonsieurMemory load(CompoundTag tag, HolderLookup.Provider registries) {
        MonsieurMemory mem = new MonsieurMemory();
        mem.affection = tag.getInt("Affection");
        mem.playerAttackCount = tag.getInt("PlayerAttacks");
        mem.rememberedGift = tag.getString("RememberedGift");
        if (tag.contains("HomeX")) mem.homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        if (tag.contains("CaveX")) mem.cavePos = new BlockPos(tag.getInt("CaveX"), tag.getInt("CaveY"), tag.getInt("CaveZ"));
        if (tag.contains("VillageX")) mem.villagePos = new BlockPos(tag.getInt("VillageX"), tag.getInt("VillageY"), tag.getInt("VillageZ"));
        if (tag.contains("FavX")) mem.favoritePos = new BlockPos(tag.getInt("FavX"), tag.getInt("FavY"), tag.getInt("FavZ"));
        return mem;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Affection", affection);
        tag.putInt("PlayerAttacks", playerAttackCount);
        tag.putString("RememberedGift", rememberedGift);
        if (homePos != null) { tag.putInt("HomeX", homePos.getX()); tag.putInt("HomeY", homePos.getY()); tag.putInt("HomeZ", homePos.getZ()); }
        if (cavePos != null) { tag.putInt("CaveX", cavePos.getX()); tag.putInt("CaveY", cavePos.getY()); tag.putInt("CaveZ", cavePos.getZ()); }
        if (villagePos != null) { tag.putInt("VillageX", villagePos.getX()); tag.putInt("VillageY", villagePos.getY()); tag.putInt("VillageZ", villagePos.getZ()); }
        if (favoritePos != null) { tag.putInt("FavX", favoritePos.getX()); tag.putInt("FavY", favoritePos.getY()); tag.putInt("FavZ", favoritePos.getZ()); }
        return tag;
    }

    public int getAffection() { return affection; }

    public void addAffection(int amount) {
        this.affection = Math.max(0, Math.min(5000, this.affection + amount));
        setDirty();
    }

    public void setAffection(int amount) {
        this.affection = Math.max(0, Math.min(5000, amount));
        setDirty();
    }

    public int getStage() {
        if (affection >= 4500) return 10;
        if (affection >= 3800) return 9;
        if (affection >= 3100) return 8;
        if (affection >= 2500) return 7;
        if (affection >= 1900) return 6;
        if (affection >= 1400) return 5;
        if (affection >= 950) return 4;
        if (affection >= 550) return 3;
        if (affection >= 200) return 2;
        return 1;
    }

    public int getPlayerAttackCount() { return playerAttackCount; }
    public void recordAttackByPlayer() { this.playerAttackCount++; setDirty(); }
    public String getRememberedGift() { return rememberedGift; }
    public void setRememberedGift(String gift) { this.rememberedGift = gift; setDirty(); }
    public boolean hasHome() { return homePos != null; }
    public BlockPos getHomePos() { return homePos; }
    public void recordHome(BlockPos pos) { this.homePos = pos.immutable(); setDirty(); }
    public void recordCaveVisit(BlockPos pos) { this.cavePos = pos.immutable(); setDirty(); }
    public void recordVillage(BlockPos pos) { this.villagePos = pos.immutable(); setDirty(); }
    public void recordFavoriteSpot(BlockPos pos) { this.favoritePos = pos.immutable(); setDirty(); }
}
