package com.monsieur;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.monsieur.entity.MonsieurEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class MonsieurCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("monsieur")
                .requires(source -> source.hasPermission(2))
                // /monsieur points <0..5000>
                .then(Commands.literal("points")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, MonsieurEntity.MAX_POINTS))
                                .executes(ctx -> {
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    List<MonsieurEntity> list = getNearbyMonsieurs(ctx.getSource());
                                    if (list.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal("Месье не найден рядом (в радиусе 64 блоков)."));
                                        return 0;
                                    }
                                    for (MonsieurEntity m : list) {
                                        m.setPoints(amount);
                                    }
                                    int stage = MonsieurEntity.calculateStageFromPoints(amount);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Установлено очков: " + amount + " / 5000 | Стадия " + stage + " (" + MonsieurEntity.getStageName(stage) + ")"
                                    ), true);
                                    return 1;
                                })))
                // /monsieur stage <1..10> (быстро ставит минимальные очки для нужной стадии)
                .then(Commands.literal("stage")
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, 10))
                                .executes(ctx -> {
                                    int stage = IntegerArgumentType.getInteger(ctx, "number");
                                    int pointsForStage = switch (stage) {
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
                                    List<MonsieurEntity> list = getNearbyMonsieurs(ctx.getSource());
                                    if (list.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal("Месье не найден рядом (в радиусе 64 блоков)."));
                                        return 0;
                                    }
                                    for (MonsieurEntity m : list) {
                                        m.setPoints(pointsForStage);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Стадия изменена на " + stage + " (" + MonsieurEntity.getStageName(stage) + ") — очков: " + pointsForStage
                                    ), true);
                                    return 1;
                                })))
                // /monsieur mood <calm | offended | unpredictable>
                .then(Commands.literal("mood")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    builder.suggest("calm");
                                    builder.suggest("offended");
                                    builder.suggest("unpredictable");
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    String type = StringArgumentType.getString(ctx, "type").toLowerCase();
                                    int moodId = switch (type) {
                                        case "offended", "обижен" -> MonsieurEntity.MOOD_SLIGHTLY_OFFENDED;
                                        case "unpredictable", "помешательство" -> MonsieurEntity.MOOD_UNPREDICTABLE;
                                        default -> MonsieurEntity.MOOD_CALM;
                                    };
                                    List<MonsieurEntity> list = getNearbyMonsieurs(ctx.getSource());
                                    if (list.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal("Месье не найден рядом (в радиусе 64 блоков)."));
                                        return 0;
                                    }
                                    for (MonsieurEntity m : list) {
                                        m.setMood(moodId);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Настроение Месье: " + MonsieurEntity.getMoodName(moodId)
                                    ), true);
                                    return 1;
                                })))
                // /monsieur info
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            List<MonsieurEntity> list = getNearbyMonsieurs(ctx.getSource());
                            if (list.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("Месье не найден рядом (в радиусе 64 блоков)."));
                                return 0;
                            }
                            MonsieurEntity m = list.get(0);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "Месье | Очки: " + m.getPoints() + "/5000 | Стадия " + m.getStage()
                                            + " (" + MonsieurEntity.getStageName(m.getStage()) + ") | Настроение: "
                                            + MonsieurEntity.getMoodName(m.getMood())
                            ), false);
                            return 1;
                        }))
        );
    }

    private static List<MonsieurEntity> getNearbyMonsieurs(CommandSourceStack source) {
        AABB box = AABB.ofSize(source.getPosition(), 128.0, 128.0, 128.0);
        return source.getLevel().getEntitiesOfClass(MonsieurEntity.class, box);
    }
}
