package com.monsieur;

import com.mojang.blaze3d.systems.RenderSystem;
import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.loader.api.FabricLoader;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;

public class MonsieurMirrorScreen extends Screen {
    private static final ResourceLocation PORTRAIT_MADAME =
            ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "textures/gui/portrait_madame.png");
    private static final ResourceLocation PORTRAIT_THEATRE =
            ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "textures/gui/portrait_theatre.png");

    private static boolean loadedFromDisk = false;
    private static boolean hasMetMonsieur = false;
    private static int savedStage = 1;
    private static final LinkedList<String> HEARD_GOSSIPS = new LinkedList<>();

    private MonsieurEntity previewMonsieur;
    private int currentTab = 0;

    public MonsieurMirrorScreen() {
        super(Component.literal("Зеркало Господина"));
        ensureLoaded();
    }

    private static Path getMirrorSavePath() {
        return FabricLoader.getInstance().getConfigDir().resolve("monsieur_mirror.txt");
    }

    private static void ensureLoaded() {
        if (loadedFromDisk) return;
        loadedFromDisk = true;
        try {
            Path path = getMirrorSavePath();
            if (Files.exists(path)) {
                String[] parts = Files.readString(path).trim().split(":");
                if (parts.length >= 2) {
                    hasMetMonsieur = Boolean.parseBoolean(parts[0]);
                    savedStage = Math.max(1, Math.min(10, Integer.parseInt(parts[1])));
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void saveToDisk() {
        try {
            Files.writeString(getMirrorSavePath(), hasMetMonsieur + ":" + savedStage);
        } catch (Exception ignored) {
        }
    }

    public static void markEncountered() {
        ensureLoaded();
        if (!hasMetMonsieur) {
            hasMetMonsieur = true;
            saveToDisk();
        }
    }

    public static void resetEncounter() {
        hasMetMonsieur = false;
        savedStage = 1;
        HEARD_GOSSIPS.clear();
        saveToDisk();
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

        int mirrorW = (int) (panelW * 0.37F);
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
        ensureLoaded();

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        MonsieurEntity liveMonsieur = null;
        if (mc.level != null && player != null) {
            AABB box = player.getBoundingBox().inflate(128.0);
            List<MonsieurEntity> list = mc.level.getEntitiesOfClass(MonsieurEntity.class, box);
            if (!list.isEmpty()) {
                liveMonsieur = list.get(0);
                int liveStage = liveMonsieur.getStage();
                if (!hasMetMonsieur || savedStage != liveStage) {
                    hasMetMonsieur = true;
                    savedStage = liveStage;
                    saveToDisk();
                }
            }
        }

        int stage = (liveMonsieur != null) ? liveMonsieur.getStage() : savedStage;
        int annoyance = (liveMonsieur != null) ? liveMonsieur.getAnnoyance() : 0;
        int archetype = (liveMonsieur != null) ? liveMonsieur.getArchetype() : 0;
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

        // 1. ЛЕВАЯ ЧАСТЬ: ТЁМНОЕ ЗЕРКАЛО
        int mirrorW = (int) (panelW * 0.37F);
        g.fill(leftX, topY, leftX + mirrorW, topY + panelH, 0xF50B0B0E);
        g.renderOutline(leftX, topY, mirrorW, panelH, 0xFF4A4A54);
        g.renderOutline(leftX + 2, topY + 2, mirrorW - 4, panelH - 4, 0xFF222228);

        int glassX1 = leftX + 5;
        int glassY1 = topY + 5;
        int glassX2 = leftX + mirrorW - 5;
        int glassY2 = topY + panelH - 36;

        if (!hasMetMonsieur) {
            g.fillGradient(glassX1, glassY1, glassX2, glassY2, 0xFF07070A, 0xFF030305);

            int cx = (glassX1 + glassX2) / 2;
            int cy = (glassY1 + glassY2) / 2 - 14;

            g.fill(cx - 14, cy - 4, cx - 8, cy + 4, 0x22FFFFFF);
            g.fill(cx - 13, cy - 3, cx - 9, cy + 3, 0xFFFFFFFF);

            g.fill(cx + 8, cy - 4, cx + 14, cy + 4, 0x2DD91E26);
            g.fill(cx + 9, cy - 3, cx + 13, cy + 3, 0xFFE62028);

            g.drawCenteredString(this.font, "§8???", leftX + mirrorW / 2, glassY2 + 7, 0xFF555560);
        } else {
            g.fillGradient(glassX1, glassY1, glassX2, glassY2, 0xFF1D1F26, 0xFF0D0E12);

            g.fill(glassX1 + 6, glassY1 + 8, glassX1 + 20, glassY1 + 9, 0x22FFFFFF);
            g.fill(glassX1 + 9, glassY1 + 12, glassX1 + 16, glassY1 + 13, 0x15FFFFFF);

            if (annoyance >= 4) {
                g.fill(glassX2 - 18, glassY1 + 10, glassX2 - 8, glassY1 + 11, 0x99AA1111);
                g.fill(glassX2 - 12, glassY1 + 11, glassX2 - 11, glassY1 + 24, 0x99AA1111);
            }
            if (annoyance >= 8) {
                g.fill(glassX1 + 8, glassY2 - 22, glassX1 + 24, glassY2 - 21, 0xCCDD1111);
                g.fill(glassX1 + 16, glassY2 - 21, glassX1 + 17, glassY2 - 8, 0xCCDD1111);
            }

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

            // Исправлено: теперь выводим stage напрямую (1..10 без лишнего +1!)
            String stageText = isPresent
                    ? ("АКТ " + stage + " • РЯДОМ")
                    : ("АКТ " + stage + " • В ТЕНИ");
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

        // 2. ПРАВАЯ ЧАСТЬ: ТЁМНЫЙ ХОРРОР-АРХИВ
        int rightPanelX = leftX + mirrorW + 2;
        int rightPanelW = panelW - mirrorW - 2;
        g.fill(rightPanelX, topY, rightPanelX + rightPanelW, topY + panelH, 0xF5131014);
        g.renderOutline(rightPanelX, topY, rightPanelW, panelH, 0xFF4A181E);
        g.renderOutline(rightPanelX + 2, topY + 2, rightPanelW - 4, panelH - 4, 0xFF281418);

        int innerX = rightPanelX + 8;
        int innerW = rightPanelW - 16;

        int frameSize = Math.min(62, (panelH - 110));
        int framesTotalW = frameSize * 2 + 16;
        int framesStartX = innerX + (innerW - framesTotalW) / 2;
        int frameY1 = topY + 10;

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

        int f2x = framesStartX + frameSize + 16;
        int f2y = frameY1 + 2;
        g.fill(f2x - 3, f2y - 3, f2x + frameSize + 3, f2y + frameSize + 3, 0xFF2E161A);
        g.renderOutline(f2x - 3, f2y - 3, frameSize + 6, frameSize + 6, 0xFF6B2830);
        g.blit(PORTRAIT_THEATRE, f2x, f2y, 0, 0, frameSize, frameSize, frameSize, frameSize);
        if (!hasMetMonsieur) {
            g.fill(f2x, f2y, f2x + frameSize, f2y + frameSize, 0x88080608);
        }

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

        int tx = textBoxX + 6;
        int ty = midY + 6;
        int tw = textBoxW - 12;

        if (currentTab == 0) {
            String whisper = getHorrorWhisper(hasMetMonsieur, isPresent, annoyance, archetype, stage);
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

    private String getHorrorWhisper(boolean met, boolean present, int annoyance, int archetype, int stage) {
        if (!met) {
            return "«Стекло холодное... Кто-то уже смотрит из-за кулис, но занавес ещё закрыт.»";
        }
        if (!present) {
            return "«Сцена пуста. Он ушёл в тень, но память о 1661-м не отпускает это место.»";
        }
        if (annoyance >= 8) {
            return "«Стекло трещит. Вы перешли черту... пьеса вот-вот оборвётся.»";
        }
        if (stage >= 2 && archetype == 1) {
            return "«Он видит кровь на вашем клинке. Теперь он не защитник — он хищник, ждущий вашей ошибки.»";
        }
        if (stage >= 2 && archetype == 2) {
            return "«Вы слишком хрупки в этом мире. Он держит в поле зрения любую тень за полверсты, чтобы не дать вам пасть.»";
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
