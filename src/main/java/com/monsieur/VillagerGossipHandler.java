package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class VillagerGossipHandler {
    private static final Map<UUID, Long> PLAYER_COOLDOWNS = new HashMap<>();
    private static final long COOLDOWN_TICKS = 140L; // Раз в 7 секунд

    // Правдивые слухи о Мсье (подсказки игроку)
    private static final String[] TRUE_RUMORS = new String[]{
            "§7Житель шепчет: §o«Говорят, в 1661 году он был великим актёром и джентльменом...»",
            "§7Житель шепчет: §o«Если принесёшь ему голубую орхидею с болот, он вспомнит ту, кого любил.»",
            "§7Житель шепчет: §o«Он обожает рыжих лис. Рядом с ними чудовище внутри него затихает.»",
            "§7Житель шепчет: §o«Не смей приводить сюда торговца с ламами! Плевок для него — смертельное оскорбление.»",
            "§7Житель шепчет: §o«Он терпеть не может наших наглых ребятишек... держи их подальше.»",
            "§7Житель шепчет: §o«Он приходит только тогда, когда в мире слишком шумно и много суеты.»",
            "§7Житель шепчет: §o«Покажи ему уважение — убери меч и поклонись, если встретишь.»"
    };

    // Ложные слухи (деревенские байки, которые могут запутать игрока)
    private static final String[] FALSE_RUMORS = new String[]{
            "§7Житель шепчет: §o«Мой дед клялся, что господин в чёрном боится обычных одуванчиков!»",
            "§7Житель шепчет: §o«Говорят, если ударить его золотым мечом, он рассыплется в прах...»",
            "§7Житель шепчет: §o«Слышал, он терпеть не может лис — сразу убегает, как увидит рыжий хвост.»",
            "§7Житель шепчет: §o«Он любит, когда вокруг него бегают и прыгают — это его веселит.»",
            "§7Житель шепчет: §o«Брось ему сырую картошку, джентльмены прошлого обожали её!»"
    };

    // Тревожные фразы, когда Мсье рядом (в радиусе 35 блоков)
    private static final String[] PANIC_WARNINGS = new String[]{
            "§c§oЖитель в ужасе: «Тс-с! Он здесь... убери оружие!»",
            "§c§oЖитель дрожит: «Высокий господин у деревни... пьеса началась!»",
            "§c§oЖитель шепчет: «Не зли его! В 1661-м он не прощал обид...»",
            "§c§oЖитель в панике: «По домам! Заприте двери, он рядом!»",
            "§c§oЖитель бормочет: «Только бы ни одна лама не плюнула в его сторону...»"
    };

    public static void register() {
        // 1. Сплетня при нажатии ПКМ по взрослому жителю
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && entity instanceof Villager villager && !villager.isBaby() && player instanceof ServerPlayer serverPlayer) {
                boolean monsieurNear = isMonsieurNear((ServerLevel) world, villager, 35.0);
                sendGossip(serverPlayer, villager, monsieurNear, true);
            }
            return InteractionResult.PASS;
        });

        // 2. Автоматический шёпот, когда игрок подходит близко к жителю и смотрит на него + паника жителей при появлении Мсье
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long gameTime = server.overworld().getGameTime();
            if (gameTime % 20L != 0L) return; // Проверяем раз в секунду

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ServerLevel level = player.serverLevel();
                AABB searchBox = player.getBoundingBox().inflate(4.5);
                List<Villager> nearbyVillagers = level.getEntitiesOfClass(Villager.class, searchBox);

                for (Villager villager : nearbyVillagers) {
                    if (villager.isBaby()) continue;

                    boolean monsieurNear = isMonsieurNear(level, villager, 35.0);

                    // Если Мсье рядом — заставляем жителя в панике убегать от него
                    if (monsieurNear) {
                        MonsieurEntity monsieur = getNearestMonsieur(level, villager, 35.0);
                        if (monsieur != null) {
                            double dx = villager.getX() - monsieur.getX();
                            double dz = villager.getZ() - monsieur.getZ();
                            villager.getNavigation().moveTo(
                                    villager.getX() + dx * 0.8,
                                    villager.getY(),
                                    villager.getZ() + dz * 0.8,
                                    1.15
                            );
                        }
                    }

                    // Если игрок смотрит в сторону жителя — показываем сплетню в Action Bar
                    if (isPlayerLookingAt(player, villager)) {
                        sendGossip(player, villager, monsieurNear, false);
                        break;
                    }
                }
            }
        });
    }

    private static boolean isMonsieurNear(ServerLevel level, Villager villager, double radius) {
        AABB box = villager.getBoundingBox().inflate(radius);
        return !level.getEntitiesOfClass(MonsieurEntity.class, box).isEmpty();
    }

    private static MonsieurEntity getNearestMonsieur(ServerLevel level, Villager villager, double radius) {
        AABB box = villager.getBoundingBox().inflate(radius);
        List<MonsieurEntity> list = level.getEntitiesOfClass(MonsieurEntity.class, box);
        return list.isEmpty() ? null : list.get(0);
    }

    private static boolean isPlayerLookingAt(ServerPlayer player, Villager villager) {
        var lookVec = player.getLookAngle().normalize();
        var toVillager = villager.getEyePosition().subtract(player.getEyePosition()).normalize();
        return lookVec.dot(toVillager) > 0.85;
    }

    private static void sendGossip(ServerPlayer player, Villager villager, boolean monsieurNear, boolean force) {
        long now = player.level().getGameTime();
        long last = PLAYER_COOLDOWNS.getOrDefault(player.getUUID(), 0L);

        if (!force && (now - last < COOLDOWN_TICKS)) {
            return;
        }
        PLAYER_COOLDOWNS.put(player.getUUID(), now);

        String message;
        if (monsieurNear) {
            message = PANIC_WARNINGS[player.getRandom().nextInt(PANIC_WARNINGS.length)];
            player.level().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8F, 1.3F);
        } else {
            // 65% шанс на правдивый слух, 35% шанс на ложную байку
            if (player.getRandom().nextFloat() < 0.65F) {
                message = TRUE_RUMORS[player.getRandom().nextInt(TRUE_RUMORS.length)];
            } else {
                message = FALSE_RUMORS[player.getRandom().nextInt(FALSE_RUMORS.length)];
            }
            player.level().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.7F, 0.9F);
        }

        // true = вывод прямо в Action Bar над хотбаром
        player.displayClientMessage(Component.literal(message), true);
    }
}
