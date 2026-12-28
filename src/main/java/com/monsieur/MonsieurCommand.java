package com.monsieur;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.monsieur.entity.MonsieurEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class MonsieurCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("monsieur")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("points")
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, MonsieurEntity.MAX_POINTS))
                                .executes(ctx -> {
                                    int value = IntegerArgumentType.getInteger(ctx, "value");
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    MonsieurMemory mem = MonsieurMemory.get(player.serverLevel());
                                    mem.getOrCreate(player.getUUID()).points = value;
                                    mem.setDirty();

                                    MonsieurEntity monsieur = findNearestMonsieur(player);
                                    if (monsieur != null) {
                                        monsieur.setPoints(value);
                                    }
                                    int stage = MonsieurEntity.calculateStageFromPoints(value);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§d[Monsieur] §fОчки: §e" + value + " / " + MonsieurEntity.MAX_POINTS + " §7(Стадия §b" + stage + "§7)"
                                    ), true);
                                    return 1;
                                })
                        )
                )
                .then(Commands.literal("stage")
                        .then(Commands.argument("stageNumber", IntegerArgumentType.integer(1, 10))
                                .executes(ctx -> {
                                    int stage = IntegerArgumentType.getInteger(ctx, "stageNumber");
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    MonsieurEntity monsieur = findNearestMonsieur(player);
                                    int pts;
                                    if (monsieur != null) {
                                        monsieur.setStage(stage);
                                        pts = monsieur.getPoints();
                                    } else {
                                        MonsieurEntity temp = MonsieurMod.MONSIEUR.create(player.serverLevel());
                                        temp.setStage(stage);
                                        pts = temp.getPoints();
                                        temp.discard();
                                    }
                                    MonsieurMemory mem = MonsieurMemory.get(player.serverLevel());
                                    mem.getOrCreate(player.getUUID()).points = pts;
                                    mem.setDirty();

                                    int finalPts = pts;
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§d[Monsieur] §fСтадия: §b" + stage + " §7(Очки: §e" + finalPts + "§7)"
                                    ), true);
                                    return 1;
                                })
                        )
                )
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
                                    MonsieurEntity monsieur = findNearestMonsieur(ctx.getSource().getPlayerOrException());
                                    if (monsieur == null) {
                                        ctx.getSource().sendFailure(Component.literal("§cРядом не найден Monsieur!"));
                                        return 0;
                                    }
                                    int moodId = switch (type) {
                                        case "offended", "обижен" -> MonsieurEntity.MOOD_SLIGHTLY_OFFENDED;
                                        case "ignoring", "игнорирует", "игнор" -> MonsieurEntity.MOOD_IGNORING;
                                        case "unpredictable", "непредсказуемый" -> MonsieurEntity.MOOD_UNPREDICTABLE;
                                        default -> MonsieurEntity.MOOD_CALM;
                                    };
                                    monsieur.setMood(moodId);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§d[Monsieur] §fНастроение изменено на: §e" + monsieur.getMoodName()
                                    ), true);
                                    return 1;
                                })
                        )
                )
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            MonsieurMemory.PlayerRecord rec = MonsieurMemory.get(player.serverLevel()).getOrCreate(player.getUUID());
                            MonsieurEntity monsieur = findNearestMonsieur(player);
                            String moodStr = (monsieur != null) ? monsieur.getMoodName() : "В тени";
                            int stage = MonsieurEntity.calculateStageFromPoints(rec.points);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§d[Monsieur] §fСтадия: §b" + stage +
                                    " §7| Очки: §e" + rec.points + "/5000" +
                                    " §7| Настроение: §a" + moodStr +
                                    " §7| Подарков получено: §d" + rec.giftsGivenToMonsieur
                            ), false);
                            return 1;
                        })
                )
        );
    }

    private static MonsieurEntity findNearestMonsieur(ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(128.0);
        List<MonsieurEntity> list = player.serverLevel().getEntitiesOfClass(MonsieurEntity.class, box);
        if (list.isEmpty()) return null;
        MonsieurEntity closest = list.get(0);
        double minDist = player.distanceToSqr(closest);
        for (MonsieurEntity m : list) {
            double d = player.distanceToSqr(m);
            if (d < minDist) {
                minDist = d;
                closest = m;
            }
        }
        return closest;
    }
}
