package com.monsieur.entity;

import com.monsieur.MonsieurFlowers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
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
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MonsieurEntity extends PathfinderMob {
    public static final int MAX_POINTS = 5000;

    // Настроения: 0 - спокойный, 1 - слегка обижен, 2 - непредсказуемый
    public static final int MOOD_CALM = 0;
    public static final int MOOD_SLIGHTLY_OFFENDED = 1;
    public static final int MOOD_UNPREDICTABLE = 2;

    // Архетип игрока (определяется со 2-3 стадии):
    // 0 - Обычный / нейтральный
    // 1 - Убийца / агрессивный (много убийств, машет мечом)
    // 2 - Хрупкий / умирающий (мало здоровья, много смертей)
    public static final int ARCHETYPE_NEUTRAL = 0;
    public static final int ARCHETYPE_KILLER = 1;
    public static final int ARCHETYPE_FRAGILE = 2;

    private static final EntityDataAccessor<Integer> POINTS = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANNOYANCE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PLAYER_ARCHETYPE = SynchedEntityData.defineId(MonsieurEntity.class, EntityDataSerializers.INT);

    private int giftCooldown = 0;
    private int teleportCooldown = 0;
    private int dodgeCooldown = 0;
    private int betrayalCooldown = 0;

    public MonsieurEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createMonsieurAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POINTS, 0);
        builder.define(STAGE, 1);
        builder.define(ANNOYANCE, 0);
        builder.define(MOOD, MOOD_CALM);
        builder.define(PLAYER_ARCHETYPE, ARCHETYPE_NEUTRAL);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // В бою он теперь ускоряется (1.45x), а не идёт пешком!
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.45D, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 48.0f, 1.0f));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Fox.class, 24.0f, 0.6f));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this,
                Monster.class,
                10,
                true,
                false,
                target -> {
                    if (target == this || !(target instanceof LivingEntity living)) return false;
                    int stage = this.getStage();
                    int arch = this.getPlayerArchetype();
                    Player nearest = this.level().getNearestPlayer(this, 48.0);
                    if (nearest == null) return false;

                    double distToMonsieur = this.distanceTo(living);
                    double distToPlayer = nearest.distanceTo(living);

                    // Если игрок УБИЙЦА: Месье почти не защищает его (только если моб в 3 блоках от самого Месье)
                    if (arch == ARCHETYPE_KILLER) {
                        return stage >= 5 && distToMonsieur < 3.5;
                    }

                    // Если игрок ХРУПКИЙ (часто умирает):
                    // На стадиях 5-6 защищает в 14 блоках, а на высокой стадии (7+) — за полкарты (до 26 блоков)!
                    if (arch == ARCHETYPE_FRAGILE) {
                        if (stage >= 7) return distToPlayer < 26.0 || distToMonsieur < 26.0;
                        if (stage >= 5) return distToPlayer < 14.0 || distToMonsieur < 14.0;
                        return false;
                    }

                    // Обычный игрок: аккуратная защита только рядом (10 блоков на 5-6 стадии, 12 блоков на 7+)
                    if (stage >= 7) return distToPlayer < 12.0;
                    if (stage >= 5) return distToPlayer < 10.0;
                    return false;
                }
        ));
    }

    public static int calculateStageFromPoints(int points) {
        if (points < 200) return 1;
        if (points < 550) return 2;
        if (points < 950) return 3;
        if (points < 1400) return 4;
        if (points < 1900) return 5;
        if (points < 2500) return 6;
        if (points < 3100) return 7;
        if (points < 3800) return 8;
        if (points < 4500) return 9;
        return 10;
    }

    // Анализ стиля игры игрока (запускается со 2-й стадии)
    private void evaluatePlayerArchetype(Player player) {
        if (!(player instanceof ServerPlayer sp)) return;

        int deaths = sp.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
        int mobKills = sp.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));
        int playerKills = sp.getStats().getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS));
        boolean holdingSwordAndSwinging = (player.getMainHandItem().getItem() instanceof SwordItem) && player.swinging;
        boolean lowHp = player.getHealth() <= player.getMaxHealth() * 0.45F;

        // Если игрок агрессивен: много убийств (25+) или машет мечом на Месье / вблизи
        if (playerKills >= 1 || mobKills >= 25 || (holdingSwordAndSwinging && this.distanceTo(player) < 8.0)) {
            setPlayerArchetype(ARCHETYPE_KILLER);
        } else if (deaths >= 2 || (lowHp && mobKills < 10)) {
            // Если игрок часто умирает или вечно побитый и слабый
            setPlayerArchetype(ARCHETYPE_FRAGILE);
        } else {
            setPlayerArchetype(ARCHETYPE_NEUTRAL);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        int stage = getStage();
        int arch = getPlayerArchetype();

        // Если игрок УБИЙЦА и пытается ударить Месье на 3+ стадии — Месье ловко уклоняется в сторону!
        if (!this.level().isClientSide() && stage >= 3 && arch == ARCHETYPE_KILLER
                && source.getEntity() instanceof Player attacker && dodgeCooldown <= 0) {
            dodgeCooldown = 30;
            Vec3 side = this.position().subtract(attacker.position()).normalize().yRot((float) (Math.PI / 2.0) * (this.random.nextBoolean() ? 1.0F : -1.0F));
            this.setDeltaMovement(side.x * 0.85, 0.35, side.z * 0.85);
            this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.8F, 1.4F);
            // Сразу запоминает, что игрок убийца, и отвечает ударом!
            setPlayerArchetype(ARCHETYPE_KILLER);
            this.setTarget(attacker);
            return false; // Урон не прошёл — увернулся!
        }

        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        if (giftCooldown > 0) giftCooldown--;
        if (teleportCooldown > 0) teleportCooldown--;
        if (dodgeCooldown > 0) dodgeCooldown--;
        if (betrayalCooldown > 0) betrayalCooldown--;

        int stage = this.getStage();

        if (stage == 1 && this.level().isDay()) {
            this.discard();
            return;
        }

        Player nearestPlayer = this.level().getNearestPlayer(this, 48.0);
        if (nearestPlayer == null || nearestPlayer.isCreative() || nearestPlayer.isSpectator()) {
            return;
        }

        // Со 2-й стадии каждые 2 секунды изучает привычки игрока (убийца он или хрупкий)
        if (stage >= 2 && this.tickCount % 40 == 0) {
            evaluatePlayerArchetype(nearestPlayer);
        }

        int arch = this.getPlayerArchetype();

        // Если игрок УБИЙЦА: Месье становится быстрее и ловчее!
        if (arch == ARCHETYPE_KILLER && stage >= 3) {
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.32);
        } else {
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25);
        }

        if (this.getTarget() == null) {
            this.getLookControl().setLookAt(nearestPlayer, 30.0F, 30.0F);
        }

        double distance = this.distanceTo(nearestPlayer);

        // --- ОСОБЫЕ РЕАКЦИИ ОТ АРХЕТИПА ИГРОКА ---
        if (arch == ARCHETYPE_KILLER) {
            // 1. Если игрок-убийца машет мечом рядом — Месье обижается и может атаковать в ответ
            if (nearestPlayer.swinging && nearestPlayer.getMainHandItem().getItem() instanceof SwordItem && distance < 6.0) {
                setMood(MOOD_SLIGHTLY_OFFENDED);
                if (stage >= 4 && betrayalCooldown <= 0) {
                    this.setTarget(nearestPlayer);
                    betrayalCooldown = 100;
                }
            }
            // 2. Если игрок-убийца ранен (слабость: HP <= 35%) на высокой стадии (7+) — Месье бьёт в спину!
            if (stage >= 7 && nearestPlayer.getHealth() <= nearestPlayer.getMaxHealth() * 0.35F && betrayalCooldown <= 0) {
                this.setTarget(nearestPlayer);
                betrayalCooldown = 160;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.2, this.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                }
            }
        } else if (arch == ARCHETYPE_FRAGILE) {
            // Если игрок ХРУПКИЙ и на высокой стадии (7+) увидел монстра вдалеке (до 26 бл.) — Месье телепортируется к врагу и убивает его!
            if (stage >= 7 && this.getTarget() != null && this.distanceTo(this.getTarget()) > 10.0 && teleportCooldown <= 0) {
                LivingEntity prey = this.getTarget();
                Vec3 behindPrey = prey.position().subtract(prey.getLookAngle().normalize().scale(1.5));
                this.teleportTo(behindPrey.x, prey.getY(), behindPrey.z);
                this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 0.8F);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 15, 0.3, 0.6, 0.3, 0.05);
                }
                teleportCooldown = 100;
            }
        }

        // --- ДИСТАНЦИЯ ПО СТАДИЯМ (если сейчас не бежит в атаку) ---
        if (this.getTarget() == null) {
            double minDist;
            double maxDist;
            double moveSpeed;

            switch (stage) {
                case 1 -> { minDist = 22.0; maxDist = 35.0; moveSpeed = 0.85; }
                case 2 -> { minDist = 15.0; maxDist = 24.0; moveSpeed = 0.90; }
                case 3 -> { minDist = 10.0; maxDist = 15.0; moveSpeed = 0.95; }
                case 4 -> { minDist = 7.0; maxDist = 11.0; moveSpeed = 1.00; }
                case 5 -> { minDist = 5.0; maxDist = 8.0; moveSpeed = 1.05; }
                case 6 -> { minDist = 3.0; maxDist = 5.0; moveSpeed = 1.05; }
                case 7 -> { minDist = 2.5; maxDist = 4.0; moveSpeed = 1.10; }
                case 8 -> { minDist = 2.0; maxDist = 3.0; moveSpeed = 1.15; }
                case 9 -> { minDist = 1.8; maxDist = 4.5; moveSpeed = 1.25; }
                default -> { minDist = 2.0; maxDist = 3.5; moveSpeed = 1.20; }
            }

            // Если игрок-убийца — Месье держит дистанцию чуть дальше на 3-6 стадиях, чтобы не подставляться под удар
            if (arch == ARCHETYPE_KILLER && stage >= 3 && stage <= 6) {
                minDist += 3.0;
                maxDist += 3.0;
            }

            if (distance > maxDist) {
                this.getNavigation().moveTo(nearestPlayer, moveSpeed);
            } else if (distance < minDist) {
                Vec3 away = this.position().subtract(nearestPlayer.position()).normalize();
                this.getNavigation().moveTo(
                        this.getX() + away.x * 4.0,
                        this.getY(),
                        this.getZ() + away.z * 4.0,
                        moveSpeed
                );
            } else {
                this.getNavigation().stop();
            }
        }

        // --- РЕАКЦИЯ НА ШУМ ---
        if (stage <= 3 && distance < 22.0 && this.tickCount % 20 == 0) {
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

        // --- СТАДИИ 6-7: Подарки (твоя Роза и Лаванда! Но НЕ для игрока-убийцы!) ---
        if ((stage == 6 || stage == 7) && arch != ARCHETYPE_KILLER && distance < 5.0 && giftCooldown <= 0 && this.tickCount % 200 == 0) {
            if (this.random.nextFloat() < 0.08F) {
                ItemStack flowerGift = this.random.nextBoolean()
                        ? new ItemStack(MonsieurFlowers.ROSE)
                        : new ItemStack(MonsieurFlowers.LAVENDER);
                this.spawnAtLocation(flowerGift);
                if (this.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.2, this.getZ(), 4, 0.3, 0.3, 0.3, 0.02);
                }
                giftCooldown = 2400;
            }
        }

        // --- СТАДИЯ 8: Одержимость ---
        if (stage == 8 && distance < 6.0 && this.tickCount % 20 == 0) {
            boolean loudNoise = nearestPlayer.isSprinting() || nearestPlayer.swinging;
            if (loudNoise && getMood() != MOOD_SLIGHTLY_OFFENDED) {
                setMood(MOOD_SLIGHTLY_OFFENDED);
            } else if (nearestPlayer.isShiftKeyDown() && getMood() == MOOD_SLIGHTLY_OFFENDED) {
                setMood(MOOD_CALM);
            }
        }

        // --- СТАДИЯ 9: Помешательство ---
        if (stage == 9) {
            if (this.tickCount % 160 == 0 && this.random.nextFloat() < 0.35F) {
                int[] moods = {MOOD_CALM, MOOD_SLIGHTLY_OFFENDED, MOOD_UNPREDICTABLE};
                setMood(moods[this.random.nextInt(moods.length)]);
            }

            if (distance > 12.0 && distance < 32.0 && teleportCooldown <= 0 && this.random.nextFloat() < 0.05F) {
                Vec3 behind = nearestPlayer.position().subtract(nearestPlayer.getLookAngle().normalize().scale(2.2));
                BlockPos targetPos = BlockPos.containing(behind.x, nearestPlayer.getY(), behind.z);
                if (this.level().getBlockState(targetPos).isAir()) {
                    this.teleportTo(behind.x, nearestPlayer.getY(), behind.z);
                    this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.4F, 0.7F);
                    teleportCooldown = 300;
                }
            }
        }
    }

    public int getPoints() {
        return this.entityData.get(POINTS);
    }

    public void setPoints(int points) {
        int clamped = Math.max(0, Math.min(MAX_POINTS, points));
        this.entityData.set(POINTS, clamped);
        int newStage = calculateStageFromPoints(clamped);
        if (this.getStage() != newStage) {
            this.entityData.set(STAGE, newStage);
        }
    }

    public void addPoints(int delta) {
        setPoints(getPoints() + delta);
    }

    public int getStage() {
        return this.entityData.get(STAGE);
    }

    public void setStage(int stage) {
        int clamped = Math.max(1, Math.min(10, stage));
        this.entityData.set(STAGE, clamped);
        int minPointsForStage = switch (clamped) {
            case 1 -> 0;
            case 2 -> 200;
            case 3 -> 550;
            case 4 -> 950;
            case 5 -> 1400;
            case 6 -> 1900;
            case 7 -> 2500;
            case 8 -> 3100;
            case 9 -> 3800;
            case 10 -> 4500;
            default -> 0;
        };
        if (calculateStageFromPoints(getPoints()) != clamped) {
            this.entityData.set(POINTS, minPointsForStage);
        }
    }

    public int getAnnoyance() {
        return this.entityData.get(ANNOYANCE);
    }

    public void setAnnoyance(int annoyance) {
        this.entityData.set(ANNOYANCE, annoyance);
    }

    public int getMood() {
        return this.entityData.get(MOOD);
    }

    public void setMood(int mood) {
        this.entityData.set(MOOD, mood);
    }

    public int getPlayerArchetype() {
        return this.entityData.get(PLAYER_ARCHETYPE);
    }

    public void setPlayerArchetype(int archetype) {
        this.entityData.set(PLAYER_ARCHETYPE, archetype);
    }

    public String getStageName() {
        return switch (getStage()) {
            case 1 -> "Незнакомец";
            case 2 -> "Наблюдатель";
            case 3 -> "Любопытство";
            case 4 -> "Знакомство";
            case 5 -> "Привязанность";
            case 6 -> "Симпатия";
            case 7 -> "Влюблённость";
            case 8 -> "Одержимость";
            case 9 -> "Помешательство";
            case 10 -> "???";
            default -> "Неизвестно";
        };
    }

    public String getMoodName() {
        return switch (getMood()) {
            case MOOD_CALM -> "Спокойный";
            case MOOD_SLIGHTLY_OFFENDED -> "Слегка обижен";
            case MOOD_UNPREDICTABLE -> "Непредсказуемый";
            default -> "Обычный";
        };
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MonsieurPoints", getPoints());
        tag.putInt("MonsieurStage", getStage());
        tag.putInt("MonsieurAnnoyance", getAnnoyance());
        tag.putInt("MonsieurMood", getMood());
        tag.putInt("MonsieurArchetype", getPlayerArchetype());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MonsieurPoints")) {
            setPoints(tag.getInt("MonsieurPoints"));
        } else if (tag.contains("MonsieurStage")) {
            setStage(tag.getInt("MonsieurStage"));
        }
        if (tag.contains("MonsieurAnnoyance")) {
            setAnnoyance(tag.getInt("MonsieurAnnoyance"));
        }
        if (tag.contains("MonsieurMood")) {
            setMood(tag.getInt("MonsieurMood"));
        }
        if (tag.contains("MonsieurArchetype")) {
            setPlayerArchetype(tag.getInt("MonsieurArchetype"));
        }
    }
}
