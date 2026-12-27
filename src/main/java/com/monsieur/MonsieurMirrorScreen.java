package com.monsieur;

import com.mojang.blaze3d.systems.RenderSystem;
import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedList;
import java.util.List;

public class MonsieurMirrorScreen extends Screen {
    private static final ResourceLocation PORTRAIT_MADAME =
            ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "textures/gui/portrait_madame.png");
    private static final ResourceLocation PORTRAIT_THEATRE =
            ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "textures/gui/portrait_theatre.png");

    private static boolean hasMetMonsieur = false;
    private static final LinkedList<String> HEARD_GOSSIPS = new LinkedList<>();

    private MonsieurEntity previewMonsieur;
    private int currentTab = 0;

    // Плавные углы поворота головы в тёмной комнате (чтобы он поворачивался медленно и жутко)
    private float smoothYaw = 0.0F;
    private float smoothPitch = 0.0F;

    public MonsieurMirrorScreen() {
        super(Component.literal("Зеркало Господина"));
    }

    public static void markEncountered() {
        hasMetMonsieur = true;
    }

    public static void resetEncounter() {
        hasMetMonsieur = false;
        HEARD_GOSSIPS.clear();
    }

    public static void recordGossip(String rawText) {
        if (rawText == null || rawText.isEmpty()) return;
        String clean = rawText.replaceAll("§.", "").trim();
        if (!HEARD_GOSSIPS.isEmpty() && HEARD_GOSSIPS.getFirst().equals(clean)) {
            return;
        }
        HEARD_GOSSIPS.addFirst(clean);
        while (HEARD_GOSSIPS.size() > 3) {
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

        int panelW = Math.min(this.width - 20, 420);
        int panelH = Math.min(this.height - 20, 232);
        int leftX = (this.width - panelW) / 2;
        int topY = (this.height - panelH) / 2;

        int mirrorW = (int) (panelW * 0.38F);
        int rightX = leftX + mirrorW + 8;
        int rightW = panelW - mirrorW - 14;

        int btnW1 = (int) (rightW * 0.56F);
        int btnW2 = rightW - btnW1 - 6;

        this.addRenderableWidget(Button.builder(
                Component.literal(currentTab == 0 ? "Шёпот деревни" : "Отражение"),
                btn -> {
                    this.currentTab = (this.currentTab == 0) ? 1 : 0;
                    btn.setMessage(Component.literal(this.currentTab == 0 ? "Шёпот деревни" : "Отражение"));
                }
        ).bounds(rightX, topY + panelH - 24, btnW1, 18).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Закрыть"),
                btn -> this.onClose()
        ).bounds(rightX + btnW1 + 6, topY + panelH - 24, btnW2, 18).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, this.width, this.height, 0xAA050508, 0xDD020204);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        MonsieurEntity liveMonsieur = null;
        if (mc.level != null && player != null) {
            AABB box = player.getBoundingBox().inflate(64.0);
            List<MonsieurEntity> list = mc.level.getEntitiesOfClass(MonsieurEntity.class, box);
            if (!list.isEmpty()) {
                liveMonsieur = list.get(0);
                hasMetMonsieur = true;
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

        int panelW = Math.min(this.width - 20, 420);
        int panelH = Math.min(this.height - 20, 232);
        int leftX = (this.width - panelW) / 2;
        int topY = (this.height - panelH) / 2;

        // ==========================================================
        // 1. ЛЕВАЯ ЧАСТЬ: ТЁМНАЯ КОМНАТА ЗА СТЕКЛОМ ЗЕРКАЛА
        // ==========================================================
        int mirrorW = (int) (panelW * 0.38F);
        g.fill(leftX, topY, leftX + mirrorW, topY + panelH, 0xF808080A);
        g.renderOutline(leftX, topY, mirrorW, panelH, 0xFF42424C);
        g.renderOutline(leftX + 2, topY + 2, mirrorW - 4, panelH - 4, 0xFF1B1B22);

        int glassX1 = leftX + 5;
        int glassY1 = topY + 5;
        int glassX2 = leftX + mirrorW - 5;
        int glassY2 = topY + panelH - 36;

        // Рисуем интерьер тёмной комнаты (глубокие тени стен, угол комнаты и тёмный пол внизу)
        g.fillGradient(glassX1, glassY1, glassX2, glassY2, 0xFF060609, 0xFF0E0D12);
        int roomFloorY = glassY2 - 28;
        // Линии угла тёмной комнаты в глубине
        int cornerLeftX = glassX1 + 18;
        int cornerRightX = glassX2 - 18;
        g.fill(cornerLeftX, glassY1 + 12, cornerLeftX + 1, roomFloorY, 0xFF15151C);
        g.fill(cornerRightX, glassY1 + 12, cornerRightX + 1, roomFloorY, 0xFF15151C);
        // Пол тёмной комнаты
        g.fillGradient(glassX1, roomFloorY, glassX2, glassY2, 0xFF121015, 0xFF050507);
        g.fill(cornerLeftX, roomFloorY, cornerRightX, roomFloorY + 1, 0xFF1C1922);

        // Крупный план 3D-головы Monsieur в тёмной комнате (без тела — только голова и маска!)
        if (this.previewMonsieur != null) {
            int centerX = (glassX1 + glassX2) / 2;
            int headY = (glassY1 + glassY2) / 2 + (hasMetMonsieur ? 34 : 44);
            int scale = hasMetMonsieur ? 108 : 118;

            float targetYaw = 0.0F;
            float targetPitch = 0.0F;

            if (hasMetMonsieur) {
                // После встречи: голова плавно и совсем немного поворачивается за пальцем/курсором
                float dx = Mth.clamp((centerX - mouseX) / 90.0F, -1.0F, 1.0F);
                float dy = Mth.clamp(((headY - 52) - mouseY) / 90.0F, -1.0F, 1.0F);
                targetYaw = dx * 16.0F;    // Небольшой жуткий поворот влево-вправо (до 16 градусов)
                targetPitch = -dy * 11.0F; // Небольшой наклон вверх-вниз (до 11 градусов)
            } else {
                // До встречи: почти неподвижен в темноте, лишь едва заметно приоткрыт из тени
                targetYaw = -4.0F;
                targetPitch = 4.0F;
            }

            this.smoothYaw = Mth.lerp(0.08F, this.smoothYaw, targetYaw);
            this.smoothPitch = Mth.lerp(0.08F, this.smoothPitch, targetPitch);

            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf cameraAngle = new Quaternionf().rotateX(this.smoothPitch * 0.008F);
            pose.mul(cameraAngle);

            float oldYBodyRot = this.previewMonsieur.yBodyRot;
            float oldYRot = this.previewMonsieur.getYRot();
            float oldXRot = this.previewMonsieur.getXRot();
            float oldYHeadRotO = this.previewMonsieur.yHeadRotO;
            float oldYHeadRot = this.previewMonsieur.yHeadRot;

            this.previewMonsieur.yBodyRot = 180.0F + this.smoothYaw * 0.4F;
            this.previewMonsieur.setYRot(180.0F + this.smoothYaw);
            this.previewMonsieur.setXRot(this.smoothPitch);
            this.previewMonsieur.yHeadRot = this.previewMonsieur.getYRot();
            this.previewMonsieur.yHeadRotO = this.previewMonsieur.getYRot();

            // Включаем режим "только голова в темноте" на время отрисовки в зеркале
            MonsieurModel.mirrorHeadOnlyMode = true;
            try {
                g.enableScissor(glassX1, glassY1, glassX2, glassY2);
                InventoryScreen.renderEntityInInventory(
                        g,
                        (float) centerX,
                        (float) headY,
                        (float) scale,
                        new Vector3f(0.0F, 0.0F, 0.0F),
                        pose,
                        cameraAngle,
                        this.previewMonsieur
                );
                g.disableScissor();
            } finally {
                MonsieurModel.mirrorHeadOnlyMode = false;
            }

            this.previewMonsieur.yBodyRot = oldYBodyRot;
            this.previewMonsieur.setYRot(oldYRot);
            this.previewMonsieur.setXRot(oldXRot);
            this.previewMonsieur.yHeadRotO = oldYHeadRotO;
            this.previewMonsieur.yHeadRot = oldYHeadRot;
        }

        // Густая тень поверх комнаты, чтобы лицо выглядывало из глубины темноты (как на обоях!)
        if (!hasMetMonsieur) {
            // До встречи: плотная темнота скрывает большую часть лица, оставляя край маски и светящиеся глаза
            g.fillGradient(glassX1, glassY1, glassX2, glassY2, 0xCC030305, 0xEE020204);
            // Тёмная виньетка снизу и сверху
            g.fillGradient(glassX1, glassY2 - 48, glassX2, glassY2, 0x44020204, 0xFF020204);
        } else {
            // После встречи: мягкая тень по краям комнаты, голова чётко видна в полумраке
            g.fillGradient(glassX1, glassY1, glassX2, glassY1 + 26, 0xB0040406, 0x00040406);
            g.fillGradient(glassX1, glassY2 - 34, glassX2, glassY2, 0x00040406, 0xD8040406);
        }

        // Тонкие блики на стекле зеркала
        g.fill(glassX1 + 6, glassY1 + 8, glassX1 + 20, glassY1 + 9, 0x1EFFFFFF);
        g.fill(glassX1 + 9, glassY1 + 12, glassX1 + 16, glassY1 + 13, 0x12FFFFFF);

        // Трещины на стекле при раздражении
        if (hasMetMonsieur && annoyance >= 4) {
            g.fill(glassX2 - 18, glassY1 + 10, glassX2 - 8, glassY1 + 11, 0x99AA1111);
            g.fill(glassX2 - 12, glassY1 + 11, glassX2 - 11, glassY1 + 24, 0x99AA1111);
        }
        if (hasMetMonsieur && annoyance >= 8) {
            g.fill(glassX1 + 8, glassY2 - 22, glassX1 + 24, glassY2 - 21, 0xCCDD1111);
            g.fill(glassX1 + 16, glassY2 - 21, glassX1 + 17, glassY2 - 8, 0xCCDD1111);
        }

        // Подпись под зеркалом
        if (!hasMetMonsieur) {
            g.drawCenteredString(this.font, "§8???", leftX + mirrorW / 2, glassY2 + 8, 0xFF555560);
        } else {
            String stageText = isPresent
                    ? ("АКТ " + (stage + 1) + " • РЯДОМ")
                    : ("АКТ " + (stage + 1) + " • В ТЕНИ");
            int stageColor = isPresent ? (annoyance >= 6 ? 0xFFE04040 : 0xFFD8D8E4) : 0xFF7A7A88;
            g.drawCenteredString(this.font, stageText, leftX + mirrorW / 2, glassY2 + 6, stageColor);

            int barX1 = leftX + 10;
            int barX2 = leftX + mirrorW - 10;
            int barY = glassY2 + 19;
            g.fill(barX1, barY, barX2, barY + 4, 0xFF1F1F26);
            float ratio = Mth.clamp(annoyance / 12.0F, 0.0F, 1.0F);
            int fillW = (int) ((barX2 - barX1) * ratio);
            int barColor = annoyance >= 8 ? 0xFFCC1111 : (annoyance >= 4 ? 0xFFB85D1E : 0xFF88889A);
            g.fill(barX1, barY, barX1 + fillW, barY + 4, barColor);
        }

        // ==========================================================
        // 2. ПРАВАЯ ЧАСТЬ: ТЁМНЫЙ ХОРРОР-АРХИВ
        // ==========================================================
        int rightPanelX = leftX + mirrorW + 2;
        int rightPanelW = panelW - mirrorW - 2;
        g.fill(rightPanelX, topY, rightPanelX + rightPanelW, topY + panelH, 0xF5131014);
        g.renderOutline(rightPanelX, topY, rightPanelW, panelH, 0xFF4A181E);
        g.renderOutline(rightPanelX + 2, topY + 2, rightPanelW - 4, panelH - 4, 0xFF281418);

        int innerX = rightPanelX + 8;
        int innerW = rightPanelW - 16;

        // --- ВЕРХ: ДВА ПОРТРЕТА 1661 В РАМКАХ ---
        int frameSize = Math.min(62, (panelH - 110));
        int framesTotalW = frameSize * 2 + 16;
        int framesStartX = innerX + (innerW - framesTotalW) / 2;
        int frameY1 = topY + 10;

        // Левый портрет (Мадам, 1661)
        g.pose().pushPose();
        g.pose().translate(framesStartX + frameSize / 2.0F, frameY1 + frameSize / 2.0F, 0.0F);
        g.pose().mulPose(new Quaternionf().rotateZ(-0.07F));
        int f1x = -frameSize / 2;
        int f1y = -frameSize / 2;
        g.fill(f1x - 3, f1y - 3, f1x + frameSize + 3, f1y + frameSize + 3, 0xFF3A2818);
        g.renderOutline(f1x - 3, f1y - 3, frameSize + 6, frameSize + 6, 0xFF7A5A32);
        RenderSystem.enableBlend();
        g.blit(PORTRAIT_MADAME, f1x, f1y, 0, 0, frameSize, frameSize, frameSize, frameSize);
        if (!hasMetMonsieur) {
            g.fill(f1x, f1y, f1x + frameSize, f1y + frameSize, 0x88080608);
        }
        g.pose().popPose();

        // Правый портрет (Театр 1661)
        int f2x = framesStartX + frameSize + 16;
        int f2y = frameY1 + 2;
        g.fill(f2x - 3, f2y - 3, f2x + frameSize + 3, f2y + frameSize + 3, 0xFF2E161A);
        g.renderOutline(f2x - 3, f2y - 3, frameSize + 6, frameSize + 6, 0xFF6B2830);
        g.blit(PORTRAIT_THEATRE, f2x, f2y, 0, 0, frameSize, frameSize, frameSize, frameSize);
        if (!hasMetMonsieur) {
            g.fill(f2x, f2y, f2x + frameSize, f2y + frameSize, 0x88080608);
        }

        // --- НИЗ: СЛЕВА УКРАШЕНИЕ (СЕРДЦА И ОРХИДЕИ), СПРАВА ОКОШКО ТЕКСТА ---
        int midY = frameY1 + frameSize + 12;
        int boxH = (topY + panelH - 30) - midY;
        int decoW = 54;

        int cxDeco = innerX + decoW / 2 - 2;
        int cyDeco = midY + boxH / 2;
        drawMiniHeart(g, cxDeco, cyDeco - 18, 0xFF9E1B24);
        drawMiniHeart(g, cxDeco - 13, cyDeco + 8, 0xFF2B2630);
        drawMiniHeart(g, cxDeco + 13, cyDeco + 8, 0xFF2B2630);
        drawMiniOrchid(g, cxDeco - 16, cyDeco - 6);
        drawMiniOrchid(g, cxDeco + 16, cyDeco - 6);
        drawMiniOrchid(g, cxDeco, cyDeco + 16);

        int textBoxX = innerX + decoW;
        int textBoxW = innerW - decoW;
        g.fill(textBoxX, midY, textBoxX + textBoxW, midY + boxH, 0xDD0B090C);
        g.renderOutline(textBoxX, midY, textBoxW, boxH, 0xFF3E2226);

        int tx = textBoxX + 7;
        int ty = midY + 7;
        int tw = textBoxW - 14;

        if (currentTab == 0) {
            String whisper = getHorrorWhisper(hasMetMonsieur, isPresent, annoyance);
            List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(Component.literal(whisper), tw);
            for (var line : lines) {
                if (ty > midY + boxH - 10) break;
                g.drawString(this.font, line, tx, ty, 0xFFD4C9C2, false);
                ty += 10;
            }
        } else {
            if (HEARD_GOSSIPS.isEmpty()) {
                List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(
                        Component.literal("§8§oВ деревне пока молчат..."),
                        tw
                );
                for (var line : lines) {
                    g.drawString(this.font, line, tx, ty, 0xFF7A6F6A, false);
                    ty += 10;
                }
            } else {
                String latest = HEARD_GOSSIPS.getFirst();
                List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(Component.literal("«" + latest + "»"), tw);
                for (var line : lines) {
                    if (ty > midY + boxH - 10) break;
                    g.drawString(this.font, line, tx, ty, 0xFFC2B5AE, false);
                    ty += 10;
                }
            }
        }
    }

    private String getHorrorWhisper(boolean met, boolean present, int annoyance) {
        if (!met) {
            return "«Стекло холодное... Кто-то уже смотрит из-за кулис, но занавес ещё закрыт.»";
        }
        if (!present) {
            return "«Сцена пуста. Он ушёл в тень, но память о 1661-м не отпускает это место.»";
        }
        if (annoyance >= 8) {
            return "«Стекло трещит. Вы перешли черту... пьеса вот-вот оборвётся.»";
        }
        if (annoyance >= 4) {
            return "«Он слышит каждый ваш лишний шаг. Не испытывайте его терпение.»";
        }
        return "«Он стоит неподвижно. В темноте под маской блестят два чужих глаза.»";
    }

    private void drawMiniHeart(GuiGraphics g, int cx, int cy, int color) {
        g.fill(cx - 3, cy - 2, cx - 1, cy + 1, color);
        g.fill(cx + 1, cy - 2, cx + 3, cy + 1, color);
        g.fill(cx - 4, cy - 1, cx + 4, cy + 1, color);
        g.fill(cx - 3, cy + 1, cx + 3, cy + 2, color);
        g.fill(cx - 2, cy + 2, cx + 2, cy + 3, color);
        g.fill(cx - 1, cy + 3, cx + 1, cy + 4, color);
    }

    private void drawMiniOrchid(GuiGraphics g, int cx, int cy) {
        int lightBlue = 0xFF56B4F5;
        int deepBlue = 0xFF2868A8;
        g.fill(cx - 1, cy - 3, cx + 1, cy - 1, lightBlue);
        g.fill(cx - 1, cy + 1, cx + 1, cy + 3, deepBlue);
        g.fill(cx - 3, cy - 1, cx - 1, cy + 1, lightBlue);
        g.fill(cx + 1, cy - 1, cx + 3, cy + 1, lightBlue);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFE6F4FF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
