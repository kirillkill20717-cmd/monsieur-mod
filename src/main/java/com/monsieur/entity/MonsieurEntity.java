package com.monsieur.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MonsieurEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANNOYANCE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);

    public MonsieurEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createMonsieurAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, 0);
        builder.define(ANNOYANCE, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // Пристально следит за игроком
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 48.0f, 0.85f));
        // Замечает лис (любит наблюдать за ними)
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Fox.class, 24.0f, 0.5f));
        // Разглядывает других мобов и существ в окружающем мире
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, LivingEntity.class, 20.0f, 0.35f));
        // Оглядывается по сторонам, изучая окружающий мир, когда никто не отвлекает
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        // На стадии 0 (наблюдение) с рассветом джентльмен растворяется в тени
        if (this.getStage() == 0 && this.level().isDay()) {
            this.discard();
            return;
        }

        Player nearestPlayer = this.level().getNearestPlayer(this, 48.0);
        if (nearestPlayer == null || nearestPlayer.isCreative() || nearestPlayer.isSpectator()) {
            return;
        }

        double distance = this.distanceTo(nearestPlayer);

        // 1. Умное соблюдение дистанции на 1-й стадии (держится в 11-22 блоках)
        if (this.getStage() == 0) {
            if (distance > 22.0) {
                this.getNavigation().moveTo(nearestPlayer, 0.85);
            } else if (distance < 11.0) {
                Vec3 away = this.position().subtract(nearestPlayer.position()).normalize();
                this.getNavigation().moveTo(
                        this.getX() + away.x * 5.0,
                        this.getY(),
                        this.getZ() + away.z * 5.0,
                        0.9
                );
            } else {
                this.getNavigation().stop();
            }

            // 2. Реакция на ШУМ рядом (Мсье ненавидит шум вблизи)
            if (distance < 20.0 && this.tickCount % 20 == 0) {
                boolean playerMakingNoise = nearestPlayer.isSprinting()
                        || (!nearestPlayer.onGround() && nearestPlayer.getDeltaMovement().y > 0.1)
                        || nearestPlayer.swinging;

                if (playerMakingNoise) {
                    int currentAnnoyance = getAnnoyance() + 1;
                    setAnnoyance(currentAnnoyance);

                    if (currentAnnoyance % 4 == 0) {
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.35F, 0.5F);
                    }

                    if (currentAnnoyance >= 12) {
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 0.6F);
                        this.discard();
                        return;
                    }
                } else if (nearestPlayer.isShiftKeyDown() && getAnnoyance() > 0) {
                    setAnnoyance(getAnnoyance() - 1);
                }
            }
        }
    }

    public int getStage() {
        return this.entityData.get(STAGE);
    }

    public void setStage(int stage) {
        this.entityData.set(STAGE, stage);
    }

    public int getAnnoyance() {
        return this.entityData.get(ANNOYANCE);
    }

    public void setAnnoyance(int annoyance) {
        this.entityData.set(ANNOYANCE, annoyance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MonsieurStage", getStage());
        tag.putInt("MonsieurAnnoyance", getAnnoyance());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MonsieurStage")) {
            setStage(tag.getInt("MonsieurStage"));
        }
        if (tag.contains("MonsieurAnnoyance")) {
            setAnnoyance(tag.getInt("MonsieurAnnoyance"));
        }
    }
}
