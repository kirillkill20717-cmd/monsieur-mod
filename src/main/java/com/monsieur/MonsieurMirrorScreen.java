package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedList;
import java.util.List;

public class MonsieurMirrorScreen extends Screen {
    // Хранилище последних услышанных сплетен жителей (до 4 штук)
    private static final LinkedList<String> HEARD_GOSSIPS = new LinkedList<>();
    private MonsieurEntity previewMonsieur;
    private int currentTab = 0; // 0 = Настроение и Сплетни, 1 = Хроники 1661 и Этикет

    public MonsieurMirrorScreen() {
        super(Component.literal("Зеркало Господина"));
    }

    public static void recordGossip(String rawText) {
        if (rawText == null || rawText.isEmpty()) return;
        String clean = rawText.replaceAll("§.", "").trim();
        if (!HEARD_GOSSIPS.isEmpty() && HEARD_GOSSIPS.getFirst().equals(clean)) {
            return;
        }
        HEARD_GOSSIPS.addFirst(clean);
        while (HEARD_GOSSIPS.size() > 4) {
            HEARD_GOSSIPS.removeLast();
        }
    }

    @Override
    protected void init() {
        super.init();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && this.previewMonsieur == null) {
            this.previewMonsieur = MonsieurMod.MONSIEUR.create(mc.level);
        }

        int panelW = Math.min(this.width - 24, 420);
        int panelH = Math.min(this.height - 24, 230);
        int leftX = (this.width - panelW) / 2;
        int topY = (this.height - panelH) / 2;

        int mirrorW = (int) (panelW * 0.38F);
        int rightX = leftX + mirrorW + 8;
        int rightW = panelW - mirrorW - 14;

        // Кнопка переключения страниц в правой части ("Сплетни и Взгляд" <-> "Этикет 1661")
        this.addRenderableWidget(Button.builder(
                Component.literal(currentTab == 0 ? "📜 Хроники 1661 →" : "← 👁 Взгляд и Слухи"),
                btn -> {
                    this.currentTab = (this.currentTab == 0) ? 1 : 0;
                    btn.setMessage(Component.literal(this.currentTab == 0 ? "📜 Хроники 1661 →" : "← 👁 Взгляд и Слухи"));
                }
        ).bounds(rightX, topY + panelH - 24, rightW - 56, 18).build());

        // Кнопка закрытия зеркала
        this.addRenderableWidget(Button.builder(
                Component.literal("Закрыть"),
                btn -> this.onClose()
        ).bounds(rightX + rightW - 52, topY + panelH - 24, 52, 18).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Затемняем фон без размытия Minecraft 1.21.1, чтобы зеркало и текст оставались идеально чёткими
        g.fillGradient(0, 0, this.width, this.height, 0x9908080C, 0xCC040406);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // super.render сам вызовет наш чёткий renderBackground и отрисует кнопки поверх всего
        super.render(g, mouseX, mouseY, partialTick);

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        // Ищем ближайшего настоящего Мсье в мире, чтобы зеркало отражало его реальную стадию и раздражение
        MonsieurEntity liveMonsieur = null;
        if (mc.level != null && player != null) {
            AABB box = player.getBoundingBox().inflate(64.0);
            List<MonsieurEntity> list = mc.level.getEntitiesOfClass(MonsieurEntity.class, box);
            if (!list.isEmpty()) {
                liveMonsieur = list.get(0);
            }
        }

        int stage = (liveMonsieur != null) ? liveMonsieur.getStage() : 0;
        int annoyance = (liveMonsieur != null) ? liveMonsieur.getAnnoyance() : 0;
        boolean isPresent = (liveMonsieur != null);

        if (this.previewMonsieur != null) {
            this.previewMonsieur.setStage(stage);
            this.previewMonsieur.setAnnoyance(annoyance);
            this.previewMonsieur.tickCount = (player != null) ? player.tickCount : 0;
        }

        int panelW = Math.min(this.width - 24, 420);
        int panelH = Math.min(this.height - 24, 230);
        int leftX = (this.width - panelW) / 2;
        int topY = (this.height - panelH) / 2;

        // === 1. ЛЕВАЯ ЧАСТЬ: ТЁМНОЕ ЗЕРКАЛО ГОСПОДИНА ===
        int mirrorW = (int) (panelW * 0.38F);
        g.fill(leftX, topY, leftX + mirrorW, topY + panelH, 0xEE111115);
        g.renderOutline(leftX, topY, mirrorW, panelH, 0xFF7A7A85);
        g.renderOutline(leftX + 2, topY + 2, mirrorW - 4, panelH - 4, 0xFF3A3A42);

        // Стекло зеркала (холодный дымчато-серый градиент)
        int glassX1 = leftX + 5;
        int glassY1 = topY + 5;
        int glassX2 = leftX + mirrorW - 5;
        int glassY2 = topY + panelH - 36;
        g.fillGradient(glassX1, glassY1, glassX2, glassY2, 0xFF23252E, 0xFF121318);

        // Диагональные блики на зеркальном стекле
        g.fill(glassX1 + 6, glassY1 + 8, glassX1 + 22, glassY1 + 10, 0x28FFFFFF);
        g.fill(glassX1 + 10, glassY1 + 13, glassX1 + 18, glassY1 + 14, 0x18FFFFFF);

        // Если Мсье раздражён (annoyance >= 4) — на зеркале появляются багровые трещины
        if (annoyance >= 4) {
            g.fill(glassX2 - 18, glassY1 + 10, glassX2 - 8, glassY1 + 11, 0x99AA1111);
            g.fill(glassX2 - 12, glassY1 + 11, glassX2 - 11, glassY1 + 24, 0x99AA1111);
        }
        if (annoyance >= 8) {
            g.fill(glassX1 + 8, glassY2 - 22, glassX1 + 24, glassY2 - 21, 0xCCDD1111);
            g.fill(glassX1 + 16, glassY2 - 21, glassX1 + 17, glassY2 - 8, 0xCCDD1111);
        }

        // Живой 3D-портрет Monsieur внутри зеркала (следит взглядом за пальцем/курсором)
        if (this.previewMonsieur != null) {
            int centerX = (glassX1 + glassX2) / 2;
            int bottomY = glassY2 - 8;
            int scale = Math.max(38, (glassY2 - glassY1) / 3);

            float lookDx = (float) (centerX - mouseX);
            float lookDy = (float) ((bottomY - scale * 1.6F) - mouseY);

            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf cameraAngle = new Quaternionf().rotateX(lookDy * 0.002F);
            pose.mul(cameraAngle);

            float oldYBodyRot = this.previewMonsieur.yBodyRot;
            float oldYRot = this.previewMonsieur.getYRot();
            float oldXRot = this.previewMonsieur.getXRot();
            float oldYHeadRotO = this.previewMonsieur.yHeadRotO;
            float oldYHeadRot = this.previewMonsieur.yHeadRot;

            this.previewMonsieur.yBodyRot = 180.0F + (float) Math.atan(lookDx / 40.0F) * 18.0F;
            this.previewMonsieur.setYRot(180.0F + (float) Math.atan(lookDx / 40.0F) * 35.0F);
            this.previewMonsieur.setXRot(-(float) Math.atan(lookDy / 40.0F) * 20.0F);
            this.previewMonsieur.yHeadRot = this.previewMonsieur.getYRot();
            this.previewMonsieur.yHeadRotO = this.previewMonsieur.getYRot();

            InventoryScreen.renderEntityInInventory(
                    g,
                    (float) centerX,
                    (float) bottomY,
                    (float) scale,
                    new Vector3f(0.0F, 0.0F, 0.0F),
                    pose,
                    cameraAngle,
                    this.previewMonsieur
            );

            this.previewMonsieur.yBodyRot = oldYBodyRot;
            this.previewMonsieur.setYRot(oldYRot);
            this.previewMonsieur.setXRot(oldXRot);
            this.previewMonsieur.yHeadRotO = oldYHeadRotO;
            this.previewMonsieur.yHeadRot = oldYHeadRot;
        }

        // Подпись стадии и присутствия под стеклом зеркала
        String stageText = isPresent
                ? ("АКТ " + (stage + 1) + " • В ТЕНИ РЯДОМ")
                : "ЗЕРКАЛО ПУСТО";
        int stageColor = isPresent ? (annoyance >= 6 ? 0xFFFF4444 : 0xFFE6E6FA) : 0xFF888899;
        g.drawCenteredString(this.font, stageText, leftX + mirrorW / 2, glassY2 + 6, stageColor);

        // Полоска раздражения / терпения под подписью
        int barX1 = leftX + 10;
        int barX2 = leftX + mirrorW - 10;
        int barY = glassY2 + 19;
        g.fill(barX1, barY, barX2, barY + 5, 0xFF2A2A32);
        float ratio = Mth.clamp(annoyance / 12.0F, 0.0F, 1.0F);
        int fillW = (int) ((barX2 - barX1) * ratio);
        int barColor = annoyance >= 8 ? 0xFFCC1111 : (annoyance >= 4 ? 0xFFD97724 : 0xFF9E9EB0);
        g.fill(barX1, barY, barX1 + fillW, barY + 5, barColor);

        // === 2. ПРАВАЯ ЧАСТЬ: ПЕРГАМЕНТ 1661 / ЖУРНАЛ НАБЛЮДЕНИЙ ===
        int rightPanelX = leftX + mirrorW + 2;
        int rightPanelW = panelW - mirrorW - 2;
        g.fill(rightPanelX, topY, rightPanelX + rightPanelW, topY + panelH, 0xF2E8DEC8);
        g.renderOutline(rightPanelX, topY, rightPanelW, panelH, 0xFF5C1A1A);
        g.renderOutline(rightPanelX + 2, topY + 2, rightPanelW - 4, panelH - 4, 0xFF8C7A5B);

        int textX = rightPanelX + 8;
        int maxTextW = rightPanelW - 16;
        int curY = topY + 8;

        // Заголовок правой страницы
        g.drawString(this.font, "§4§lТЕАТРАЛЬНЫЙ ДНЕВНИК • 1661", textX, curY, 0xFF4A1212, false);
        curY += 12;
        g.fill(textX, curY, textX + maxTextW, curY + 1, 0x665C1A1A);
        curY += 5;

        if (currentTab == 0) {
            // Блок 1: Живое мнение Мсье об игроке
            g.drawString(this.font, "§8Взгляд Господина:", textX, curY, 0xFF3B3228, false);
            curY += 10;

            String quote = getMonsieurOpinion(player, isPresent, stage, annoyance);
            List<net.minecraft.util.FormattedCharSequence> quoteLines = this.font.split(Component.literal(quote), maxTextW);
            for (var line : quoteLines) {
                g.drawString(this.font, line, textX, curY, 0xFF1F1914, false);
                curY += 9;
            }

            curY += 5;
            g.fill(textX, curY, textX + maxTextW, curY + 1, 0x445C1A1A);
            curY += 5;

            // Блок 2: Архив сплетен жителей
            g.drawString(this.font, "§8Шёпот деревни (последние слухи):", textX, curY, 0xFF3B3228, false);
            curY += 11;

            if (HEARD_GOSSIPS.isEmpty()) {
                List<net.minecraft.util.FormattedCharSequence> emptyLines = this.font.split(
                        Component.literal("§oПока вы не слышали ни одной сплетни. Подойдите к жителям в деревне..."),
                        maxTextW
                );
                for (var line : emptyLines) {
                    g.drawString(this.font, line, textX, curY, 0xFF5E5346, false);
                    curY += 9;
                }
            } else {
                for (String gossip : HEARD_GOSSIPS) {
                    if (curY > topY + panelH - 36) break;
                    List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(Component.literal("• " + gossip), maxTextW);
                    for (var line : lines) {
                        if (curY > topY + panelH - 36) break;
                        g.drawString(this.font, line, textX, curY, 0xFF2B221A, false);
                        curY += 9;
                    }
                    curY += 2;
                }
            }
        } else {
            // Вторая вкладка: Правила этикета и лор 1661 года
            g.drawString(this.font, "§8Правила хорошего тона:", textX, curY, 0xFF3B3228, false);
            curY += 11;

            String[] notes = new String[]{
                    "§4I. Тишина: §0Он не выносит бега, прыжков и звона оружия рядом с собой.",
                    "§4II. Память 1661: §0Голубая орхидея способна смягчить его каменное сердце.",
                    "§4III. Лесные гости: §0Рыжие лисы пробуждают в нём прежнего человека.",
                    "§4IV. Оскорбление: §0Никогда не подводите к нему торговца с ламами и детей."
            };

            for (String note : notes) {
                if (curY > topY + panelH - 34) break;
                List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(Component.literal(note), maxTextW);
                for (var line : lines) {
                    g.drawString(this.font, line, textX, curY, 0xFF1F1914, false);
                    curY += 9;
                }
                curY += 3;
            }
        }
    }

    private String getMonsieurOpinion(Player player, boolean isPresent, int stage, int annoyance) {
        if (player != null && player.getMainHandItem().is(Items.BLUE_ORCHID)) {
            return "«Голубая орхидея... Откуда вы знаете об этом цветке? Подойдите ближе.»";
        }
        if (!isPresent) {
            return "«Сцена пуста, но занавес не опущен. Когда в мире станет слишком шумно, я вернусь.»";
        }
        if (annoyance >= 8) {
            return "«Ваша грубость переходит все границы! Ещё один лишний звук — и пьеса окончена.»";
        }
        if (annoyance >= 4) {
            return "«Слишком много суеты. Умерьте шаг, если не хотите увидеть мою истинную роль.»";
        }
        if (player != null && player.isShiftKeyDown()) {
            return "«Вы знаете цену тишине и вежливости. Весьма достойно...»";
        }
        return "«Я наблюдаю за вами из тени. Не нарушайте покой этого вечера.»";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
