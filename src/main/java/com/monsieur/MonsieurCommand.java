package com.monsieur;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class MonsieurCommand {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("monsieur")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.literal("points")
                            .then(Commands.argument("value", IntegerArgumentType.integer(0, 5000))
                                    .executes(ctx -> {
                                        int points = IntegerArgumentType.getInteger(ctx, "value");
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        ServerLevel level = player.serverLevel();
                                        MonsieurMemory memory = MonsieurMemory.get(level);
                                        memory.setAffection(points);

                                        MonsieurEntity m = findNearestMonsieur(level, player);
                                        if (m != null) m.syncFromMemory(memory);

                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                "§d[Monsieur] §fОчки установлены на §e" + points + " / 5000 §7(Стадия " + memory.getStage() + ")"
                                        ), false);
                                        return 1;
                                    })))
                    .then(Commands.literal("stage")
                            .then(Commands.argument("num", IntegerArgumentType.integer(1, 10))
                                    .executes(ctx -> {
                                        int stage = IntegerArgumentType.getInteger(ctx, "num");
                                        int[] thresholds = {0, 0, 200, 550, 950, 1400, 1900, 2500, 3100, 3800, 4500};
                                        int points = thresholds[stage];

                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        ServerLevel level = player.serverLevel();
                                        MonsieurMemory memory = MonsieurMemory.get(level);
                                        memory.setAffection(points);

                                        MonsieurEntity m = findNearestMonsieur(level, player);
                                        if (m != null) m.syncFromMemory(memory);

                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                "§d[Monsieur] §fУстановлена стадия §e" + stage + " §7(" + points + " очков)"
                                        ), false);
                                        return 1;
                                    })))
                    .then(Commands.literal("mood")
                            .then(Commands.argument("type", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        builder.suggest("calm");
                                        builder.suggest("offended");
                                        builder.suggest("ignoring");
                                        builder.suggest("unpredictable");
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        String type = StringArgumentType.getString(ctx, "type").toLowerCase();
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        MonsieurEntity m = findNearestMonsieur(player.serverLevel(), player);
                                        if (m == null) {
                                            ctx.getSource().sendFailure(Component.literal("§cРядом нет Мсье."));
                                            return 0;
                                        }
                                        int mood = switch (type) {
                                            case "offended" -> MonsieurEntity.MOOD_OFFENDED;
                                            case "ignoring" -> MonsieurEntity.MOOD_IGNORING;
                                            case "unpredictable" -> MonsieurEntity.MOOD_UNPREDICTABLE;
                                            default -> MonsieurEntity.MOOD_CALM;
                                        };
                                        m.setMood(mood);
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[Monsieur] §fНастроение изменено на: §e" + type), false);
                                        return 1;
                                    })))
                    .then(Commands.literal("info")
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                ServerLevel level = player.serverLevel();
                                MonsieurMemory memory = MonsieurMemory.get(level);
                                MonsieurEntity m = findNearestMonsieur(level, player);
                                String moodStr = (m == null) ? "нет рядом" : String.valueOf(m.getMood());
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "§d[Monsieur] §fСтадия: §e" + memory.getStage() +
                                                " §f| Очки: §e" + memory.getAffection() + "/5000" +
                                                " §f| Настроение: §e" + moodStr
                                ), false);
                                return 1;
                            }))
            );
        });
    }

    private static MonsieurEntity findNearestMonsieur(ServerLevel level, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(64.0);
        List<MonsieurEntity> list = level.getEntitiesOfClass(MonsieurEntity.class, box);
        return list.isEmpty() ? null : list.get(0);
    }
}
