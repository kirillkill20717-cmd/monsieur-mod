package com.monsieur.entity;

import com.monsieur.MonsieurMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MonsieurEntity extends PathfinderMob {
    public static final int MOOD_CALM = 0;
    public static final int MOOD_OFFENDED = 1;
    public static final int MOOD_IGNORING = 2;
    public static final int MOOD_UNPREDICTABLE = 3;

    public static final int ARCHETYPE_NORMAL = 0;
    public static final int ARCHETYPE_KILLER = 1;
    public static final int ARCHETYPE_FRAGILE = 2;

    public static final int ACTION_NONE = 0;
    public static final int ACTION_INSPECTING = 1;
    public static final int ACTION_PURRING = 2;

    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AFFECTION = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANNOYANCE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ARCHETYPE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_STATE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);

    int giftCooldown = 140;
    int actionTimer = 0;
    int doorCooldown = 0;
    int remarkCooldown = 200;
    int chaseTimer = 0;
    int chaseCooldown = 600;
    int hiddenTicks = 0;
    int shadowTimer = 0;
    boolean cluePlantedThisInspect = false;
    Vec3 lastKnownPlayerPos = null;
    Vec3 shadowPos = null;
    BlockPos inspectedBlockPos = null;
    final Set<UUID> ownDroppedGifts = new HashSet<>();

    public MonsieurEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createMonsieurAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, 1);
        builder.define(AFFECTION, 0);
        builder.define(ANNOYANCE, 0);
        builder.define(MOOD, MOOD_CALM);
        builder.define(ARCHETYPE, ARCHETYPE_NORMAL);
        builder.define(ACTION_STATE, ACTION_NONE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.45D, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 48.0f, 1.0f) {
            @Override
            public boolean canUse() {
                return MonsieurEntity.this.getMood() != MOOD_IGNORING && super.canUse();
            }
        });
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Fox.class, 24.0f, 0.6f));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !(target instanceof MonsieurEntity) && shouldDefendAgainst(target)));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> target instanceof Player p && shouldAttackWeakPlayer(p)));
    }

    private boolean shouldDefendAgainst(LivingEntity monster) {
        int stage = getStage();
        int arch = getArchetype();
        if (stage < 5 || getMood() == MOOD_OFFENDED || getMood() == MOOD_IGNORING) return false;

        Player nearestPlayer = this.level().getNearestPlayer(this, 32.0);
        if (nearestPlayer == null || nearestPlayer.isCreative() || nearestPlayer.isSpectator()) return false;

        double distToPlayer = monster.distanceTo(nearestPlayer);
        double distToSelf = monster.distanceTo(this);

        if (arch == ARCHETYPE_KILLER) return distToSelf <= 3.5;
        if (arch == ARCHETYPE_FRAGILE) return (stage >= 7) ? distToPlayer <= 26.0 : distToPlayer <= 14.0;
        return (stage >= 7) ? distToPlayer <= 12.0 : distToPlayer <= 10.0;
    }

    private boolean shouldAttackWeakPlayer(Player player) {
        if (this.chaseTimer > 0 || player.isCreative() || player.isSpectator()) return false;
        return getStage() >= 7 && getArchetype() == ARCHETYPE_KILLER && (player.getHealth() / player.getMaxHealth()) <= 0.35F;
    }
    

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        InteractionResult res = MonsieurInteractions.handleInteract(this, player, hand);
        return res != InteractionResult.PASS ? res : super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (MonsieurInteractions.handleHurt(this, source)) return false;
        return super.hurt(source, amount);
    }
    
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) return;

        MonsieurMemory memory = MonsieurMemory.get(serverLevel);
        if (this.tickCount == 1 || this.tickCount % 20 == 0) syncFromMemory(memory);

        int stage = getStage();
        int mood = getMood();

        if (this.actionTimer > 0 && --this.actionTimer == 0) {
            setActionState(ACTION_NONE);
            this.inspectedBlockPos = null;
            this.cluePlantedThisInspect = false;
        }
        if (this.doorCooldown > 0) this.doorCooldown--;
        if (this.remarkCooldown > 0) this.remarkCooldown--;
        if (this.chaseCooldown > 0) this.chaseCooldown--;

        if (stage == 1 && serverLevel.isDay()) {
            vanishInBlackSmoke(serverLevel);
            return;
        }

        Player nearestPlayer = serverLevel.getNearestPlayer(this, 128.0);
        if (nearestPlayer == null || nearestPlayer.isCreative() || nearestPlayer.isSpectator()) return;

                double distance = this.distanceTo(nearestPlayer);

        if (nearestPlayer instanceof ServerPlayer sp) {
            if (distance < 36.0) com.monsieur.MonsieurAdvancements.grant(sp, "root");
            if (stage >= 5) com.monsieur.MonsieurAdvancements.grant(sp, "stage_5");
            if (stage >= 10) com.monsieur.MonsieurAdvancements.grant(sp, "stage_10");
        }

        // Тикаем тень за окном / в лесу
        MonsieurHorrorEvents.tickShadowPhantom(this, serverLevel, nearestPlayer);

        // Если активна игра в прятки-догонялки
        if (this.chaseTimer > 0) {
            if (this.tickCount % 5 == 0 && this.doorCooldown == 0) {
                MonsieurBehavior.handleDoorPassage(this, serverLevel, nearestPlayer);
            }
            if (this.tickCount % 30 == 0 && this.getRandom().nextFloat() < 0.35F) {
                MonsieurHorrorEvents.triggerParanoiaEffect(this, serverLevel, nearestPlayer);
            }
            MonsieurHorrorEvents.tickHideAndSeek(this, serverLevel, nearestPlayer, memory);
            return;
        }

        // Ночной запуск пряток на стадии 6+ (раз в пару минут с шансом)
        if (stage >= 6 && serverLevel.isNight() && this.chaseCooldown == 0 && distance < 16.0 && this.tickCount % 200 == 0 && this.getRandom().nextFloat() < 0.35F) {
            MonsieurHorrorEvents.startHideAndSeek(this, serverLevel, nearestPlayer);
            return;
        }

        // Ночные эффекты паранойи (тушение факелов, фантомные шаги, тень вдали)
        if (stage >= 5 && serverLevel.isNight() && distance < 22.0 && this.tickCount % 260 == 0) {
            if (this.getRandom().nextFloat() < 0.45F) {
                MonsieurHorrorEvents.triggerParanoiaEffect(this, serverLevel, nearestPlayer);
            } else if (stage <= 9) {
                MonsieurHorrorEvents.spawnShadowPhantom(this, serverLevel, nearestPlayer);
            }
        }

        if (stage <= 2) {
            Vec3 toMonsieur = this.position().subtract(nearestPlayer.position()).normalize();
            boolean movingToward = nearestPlayer.getDeltaMovement().dot(toMonsieur) > 0.04;
            if (movingToward && !nearestPlayer.hasLineOfSight(this)) {
                vanishInBlackSmoke(serverLevel);
                return;
            }
        }

        if (this.tickCount % 40 == 0 && nearestPlayer instanceof ServerPlayer sp) {
            MonsieurBehavior.updatePlayerArchetype(this, sp, memory);
        }

        if (this.inspectedBlockPos != null) {
            double distToBlock = this.position().distanceTo(Vec3.atCenterOf(this.inspectedBlockPos));
            if (distToBlock <= 1.65) {
                this.getNavigation().stop();
                setActionState(ACTION_INSPECTING);
                // Подкидываем улику/подарок в сундук с шансом 40%
                if (!this.cluePlantedThisInspect && stage >= 4 && this.getRandom().nextFloat() < 0.40F) {
                    this.cluePlantedThisInspect = true;
                    MonsieurHorrorEvents.plantClueInChest(this, serverLevel, nearestPlayer, this.inspectedBlockPos);
                }
            } else {
                setActionState(ACTION_NONE);
            }
        }

        if (mood == MOOD_IGNORING) {
            Vec3 awayLook = this.position().add(this.position().subtract(nearestPlayer.position()));
            this.getLookControl().setLookAt(awayLook.x, this.getEyeY(), awayLook.z, 25.0F, 25.0F);
        } else if (this.inspectedBlockPos != null) {
            this.getLookControl().setLookAt(this.inspectedBlockPos.getX() + 0.5, this.inspectedBlockPos.getY() + 0.5, this.inspectedBlockPos.getZ() + 0.5, 30.0F, 30.0F);
        } else {
            this.getLookControl().setLookAt(nearestPlayer, 30.0F, 30.0F);
        }

        if (this.tickCount % 5 == 0 && this.doorCooldown == 0) {
            MonsieurBehavior.handleDoorPassage(this, serverLevel, nearestPlayer);
        }

        if (stage >= 5 && nearestPlayer.isSleeping() && distance < 14.0) {
            if (distance > 2.5) this.getNavigation().moveTo(nearestPlayer, 1.0);
            else {
                this.getNavigation().stop();
                sendRemark(nearestPlayer, "§7§o«Спите спокойно. Я присмотрю за тенями.»");
            }
        }

        if (this.tickCount % 100 == 0 && mood == MOOD_CALM && distance < 36.0) {
            memory.addAffection(nearestPlayer.isShiftKeyDown() ? 10 : 5);
            syncFromMemory(memory);
        }

        if (this.tickCount % 15 == 0 && distance < 8.0) {
            MonsieurInteractions.checkIncomingPlayerGifts(this, serverLevel, nearestPlayer, memory);
        }

        if (stage >= 2 && mood == MOOD_CALM && distance < 22.0 && --this.giftCooldown <= 0) {
            this.giftCooldown = (stage >= 6) ? 1400 : 2200;
            MonsieurInteractions.giveGiftToPlayer(this, serverLevel, nearestPlayer, memory, stage);
        }

        if (this.tickCount % 120 == 0 && stage >= 3 && this.inspectedBlockPos == null && !this.getNavigation().isInProgress()) {
            MonsieurBehavior.tryInspectNearbyBlock(this, serverLevel, nearestPlayer);
        }

        MonsieurBehavior.handleSpecialTeleports(this, serverLevel, nearestPlayer, distance, stage);

        if (this.getTarget() == null && !nearestPlayer.isSleeping() && this.inspectedBlockPos == null) {
            MonsieurBehavior.handleStageMovement(this, nearestPlayer, distance, stage);
        }

        if (distance < 22.0 && this.tickCount % 20 == 0) {
            MonsieurBehavior.handleNoiseReaction(this, serverLevel, nearestPlayer, stage);
        }
    }

    public void vanishInBlackSmoke(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.1, this.getZ(), 24, 0.35, 0.85, 0.35, 0.02);
        level.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1.1, this.getZ(), 14, 0.3, 0.7, 0.3, 0.03);
        level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.45F, 0.55F);
        this.discard();
    }

    public void sendRemark(Player player, String text) {
        if (this.remarkCooldown > 0) return;
        this.remarkCooldown = 260;
        player.displayClientMessage(Component.literal(text), true);
    }

    public void syncFromMemory(MonsieurMemory memory) {
        setAffection(memory.getAffection());
        setStage(memory.getStage());
    }

    public int getStage() { return this.entityData.get(STAGE); }
    public void setStage(int stage) { this.entityData.set(STAGE, Math.max(1, Math.min(10, stage))); }
    public int getAffection() { return this.entityData.get(AFFECTION); }
    public void setAffection(int affection) { this.entityData.set(AFFECTION, Math.max(0, Math.min(5000, affection))); }
    public int getAnnoyance() { return this.entityData.get(ANNOYANCE); }
    public void setAnnoyance(int annoyance) { this.entityData.set(ANNOYANCE, annoyance); }
    public int getMood() { return this.entityData.get(MOOD); }
    public void setMood(int mood) { this.entityData.set(MOOD, mood); }
    public int getArchetype() { return this.entityData.get(ARCHETYPE); }
    public void setArchetype(int archetype) { this.entityData.set(ARCHETYPE, archetype); }
    public int getActionState() { return this.entityData.get(ACTION_STATE); }
    public void setActionState(int state) { this.entityData.set(ACTION_STATE, state); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MonsieurStage", getStage());
        tag.putInt("MonsieurAffection", getAffection());
        tag.putInt("MonsieurAnnoyance", getAnnoyance());
        tag.putInt("MonsieurMood", getMood());
        tag.putInt("MonsieurArchetype", getArchetype());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MonsieurStage")) setStage(tag.getInt("MonsieurStage"));
        if (tag.contains("MonsieurAffection")) setAffection(tag.getInt("MonsieurAffection"));
        if (tag.contains("MonsieurAnnoyance")) setAnnoyance(tag.getInt("MonsieurAnnoyance"));
        if (tag.contains("MonsieurMood")) setMood(tag.getInt("MonsieurMood"));
        if (tag.contains("MonsieurArchetype")) setArchetype(tag.getInt("MonsieurArchetype"));
    }
}
