package com.soulbound.deltarune;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHand;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GuiSoulboundBattle extends GuiScreen {
    private static class Bullet {
        float x, y, vx, vy;
        boolean grazed;
        Bullet(float x, float y, float vx, float vy) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        }
    }

    private final EntityLivingBase enemy;
    private float enemyHp;
    private final float enemyMaxHp;
    private int mercy = 0;
    private int tp = 0;

    private int state = 0; // 0 = Menu, 1 = Enemy Bullet Dodge, 2 = Message
    private int selectedBtn = 0;
    private String message = "";

    private int animTimer = 0;
    private int playerPose = 0; // 0 = Idle, 1 = Slash, 2 = Act
    private int poseTicks = 0;

    private float soulX, soulY;
    private int invulnTicks = 0;
    private int dodgeTimer = 0;
    private final List<Bullet> bullets = new ArrayList<>();
    private final Random rand = new Random();

    public GuiSoulboundBattle(EntityLivingBase enemy) {
        this.enemy = enemy;
        this.enemyHp = enemy.getHealth();
        this.enemyMaxHp = enemy.getMaxHealth();
        this.message = "* " + enemy.getName() + " blocks your way!";
    }

    private String getButtonLabel(int index) {
        if (index == 0) return "FIGHT";
        if (index == 1) return "ACT";
        if (index == 2) return "ITEM";
        return "MERCY";
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        animTimer++;
        if (poseTicks > 0) {
            poseTicks--;
            if (poseTicks == 0) playerPose = 0;
        }

        // 1. Deltarune black background + scrolling purple grid
        drawRect(0, 0, width, height, 0xFF000000);
        int gridSize = 28;
        int offset = (animTimer / 2) % gridSize;
        for (int gx = -gridSize + offset; gx < width; gx += gridSize) {
            drawRect(gx, 0, gx + 1, height, 0xFF281238);
        }
        for (int gy = -gridSize + offset; gy < height; gy += gridSize) {
            drawRect(0, gy, width, gy + 1, 0xFF281238);
        }

        int dockTop = height - 92;

        // 2. Vertical TP Bar on the left
        int tpX = 16;
        int tpTop = 28;
        int tpH = dockTop - 44;
        drawRect(tpX - 1, tpTop - 1, tpX + 13, tpTop + tpH + 1, 0xFFFFFFFF);
        drawRect(tpX, tpTop, tpX + 12, tpTop + tpH, 0xFF220808);
        int fillH = (int) (tpH * (tp / 100f));
        if (fillH > 0) {
            drawRect(tpX, tpTop + tpH - fillH, tpX + 12, tpTop + tpH, 0xFFFF8800);
        }
        drawString(fontRenderer, "T", tpX + 16, tpTop + 10, 0xFFFFFFFF);
        drawString(fontRenderer, "P", tpX + 16, tpTop + 22, 0xFFFFFFFF);
        drawString(fontRenderer, tp + "%", tpX + 15, tpTop + 40, 0xFFFFCC00);

        // 3. Player model on the left & Enemy model on the right
        int stageY = dockTop - 26;
        int playerX = width / 4 + 10;
        if (playerPose == 1) playerX += 24;
        if (playerPose == 2) stageY -= 6;

        GlStateManager.color(1f, 1f, 1f, 1f);
        GuiInventory.drawEntityOnScreen(playerX, stageY, 44, -40f, 0f, mc.player);
        if (playerPose == 1) {
            int ex = (width * 3) / 4 - 10;
            drawRect(ex - 25, stageY - 60 + (poseTicks * 3), ex + 15, stageY - 57 + (poseTicks * 3), 0xFFFFFFFF);
        }

        int enemyX = (width * 3) / 4 - 10;
        GuiInventory.drawEntityOnScreen(enemyX, stageY, 44, 40f, 0f, enemy);

        // Enemy HP & Mercy bars above enemy
        int eBarW = 70;
        drawString(fontRenderer, enemy.getName(), enemyX - eBarW / 2, stageY - 108, 0xFFFFFFFF);
        drawRect(enemyX - eBarW / 2, stageY - 96, enemyX + eBarW / 2, stageY - 90, 0xFF551111);
        float eRatio = Math.max(0f, Math.min(1f, enemyHp / enemyMaxHp));
        drawRect(enemyX - eBarW / 2, stageY - 96, enemyX - eBarW / 2 + (int) (eBarW * eRatio), stageY - 90, 0xFF33FF33);

        drawRect(enemyX - eBarW / 2, stageY - 88, enemyX + eBarW / 2, stageY - 83, 0xFF443300);
        drawRect(enemyX - eBarW / 2, stageY - 88, enemyX - eBarW / 2 + (int) (eBarW * (mercy / 100f)), stageY - 83, 0xFFFFFF00);

        // 4. Center Green-Bordered Bullet Box during Enemy Turn
        if (state == 1) {
            updateAndDrawBulletBox();
        }

        // 5. Deltarune Bottom Command Dock + Dialogue Box
        int boxLeft = 24;
        int boxRight = width - 24;
        int cmdTop = dockTop;
        int msgTop = dockTop + 28;

        drawRect(boxLeft, cmdTop, boxLeft + 210, msgTop, 0xFF00FFFF);
        drawRect(boxLeft + 2, cmdTop + 2, boxLeft + 208, msgTop, 0xFF000000);

        fontRenderer.drawString(mc.player.getName().toUpperCase(), boxLeft + 8, cmdTop + 5, 0xFFFFFFFF);
        fontRenderer.drawString("HP " + (int) SoulboundMod.playerHp + "/" + (int) SoulboundMod.playerMaxHp, boxLeft + 115, cmdTop + 5, 0xFFFFFFFF);

        for (int i = 0; i < 4; i++) {
            int bx = boxLeft + 6 + i * 49;
            int by = cmdTop + 15;
            boolean sel = (state == 0 && selectedBtn == i);
            int border = sel ? 0xFFFFFF00 : 0xFFFF8800;
            drawRect(bx, by, bx + 45, by + 12, border);
            drawRect(bx + 1, by + 1, bx + 44, by + 11, 0xFF000000);
            drawCenteredString(fontRenderer, getButtonLabel(i), bx + 22, by + 2, sel ? 0xFFFFFF00 : 0xFFFF8800);
        }

        drawRect(boxLeft, msgTop, boxRight, height - 8, 0xFFFFFFFF);
        drawRect(boxLeft + 2, msgTop + 2, boxRight - 2, height - 10, 0xFF000000);
        fontRenderer.drawString(message, boxLeft + 14, msgTop + 14, 0xFFFFFFFF);
        fontRenderer.drawString("ARROWS/WASD: Move | ENTER: Select | ESC: Flee", boxLeft + 14, height - 22, 0xFF888888);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void updateAndDrawBulletBox() {
        int bw = 110;
        int bh = 90;
        int bx1 = width / 2 - bw / 2;
        int by1 = height / 2 - bh / 2 - 15;
        int bx2 = bx1 + bw;
        int by2 = by1 + bh;

        drawRect(bx1 - 3, by1 - 3, bx2 + 3, by2 + 3, 0xFF00FF00);
        drawRect(bx1, by1, bx2, by2, 0xFF000000);

        float spd = 2.4f;
        if (Keyboard.isKeyDown(Keyboard.KEY_LEFT) || Keyboard.isKeyDown(Keyboard.KEY_A)) soulX -= spd;
        if (Keyboard.isKeyDown(Keyboard.KEY_RIGHT) || Keyboard.isKeyDown(Keyboard.KEY_D)) soulX += spd;
        if (Keyboard.isKeyDown(Keyboard.KEY_UP) || Keyboard.isKeyDown(Keyboard.KEY_W)) soulY -= spd;
        if (Keyboard.isKeyDown(Keyboard.KEY_DOWN) || Keyboard.isKeyDown(Keyboard.KEY_S)) soulY += spd;

        soulX = Math.max(bx1 + 2, Math.min(bx2 - 10, soulX));
        soulY = Math.max(by1 + 2, Math.min(by2 - 9, soulY));

        if (invulnTicks > 0) invulnTicks--;
        if (invulnTicks % 4 < 2) {
            SoulboundHud.drawHeart((int) soulX, (int) soulY, 0xFFFF1A1A);
        }

        dodgeTimer++;
        if (dodgeTimer % 12 == 0) {
            float sx = bx1 + 8 + rand.nextInt(bw - 16);
            bullets.add(new Bullet(sx, by1 + 2, (rand.nextFloat() - 0.5f) * 1.4f, 1.8f));
        }

        Iterator<Bullet> it = bullets.iterator();
        while (it.hasNext()) {
            Bullet b = it.next();
            b.x += b.vx;
            b.y += b.vy;
            drawRect((int) b.x - 2, (int) b.y - 2, (int) b.x + 2, (int) b.y + 2, 0xFFFFFFFF);

            float dx = b.x - (soulX + 4);
            float dy = b.y - (soulY + 3);
            float distSq = dx * dx + dy * dy;

            if (distSq < 180 && !b.grazed) {
                b.grazed = true;
                tp = Math.min(100, tp + 4);
            }
            if (distSq < 22 && invulnTicks == 0) {
                invulnTicks = 25;
                SoulboundMod.playerHp = Math.max(1f, SoulboundMod.playerHp - 3f);
            }
            if (b.y > by2) it.remove();
        }

        if (dodgeTimer >= 160) {
            bullets.clear();
            state = 0;
            message = "* Your turn! Choose an action.";
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        if (state == 0) {
            if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_A) {
                selectedBtn = (selectedBtn + 3) % 4;
            } else if (keyCode == Keyboard.KEY_RIGHT || keyCode == Keyboard.KEY_D) {
                selectedBtn = (selectedBtn + 1) % 4;
            } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_SPACE) {
                executeCommand();
            }
        } else if (state == 2 && (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_SPACE)) {
            startEnemyTurn();
        }
    }

    private void executeCommand() {
        if (selectedBtn == 0) { // FIGHT
            mc.player.swingArm(EnumHand.MAIN_HAND);
            playerPose = 1;
            poseTicks = 15;
            float dmg = 6.0f + SoulboundMod.playerLevel * 2.0f;
            enemyHp = Math.max(0f, enemyHp - dmg);
            tp = Math.min(100, tp + 10);
            if (enemyHp <= 0f) {
                enemy.setDead();
                SoulboundMod.playerExp += 25;
                if (SoulboundMod.playerExp >= SoulboundMod.playerMaxExp) {
                    SoulboundMod.playerLevel++;
                    SoulboundMod.playerExp -= SoulboundMod.playerMaxExp;
                    SoulboundMod.playerMaxHp += 5;
                    SoulboundMod.playerHp = SoulboundMod.playerMaxHp;
}
mc.displayGuiScreen(null);
return;
}
message = "* You slashed " + enemy.getName() + " for " + (int) dmg + " DMG!";
state = 2;
} else if (selectedBtn == 1) { // ACT
mc.player.swingArm(EnumHand.MAIN_HAND);
playerPose = 2;
poseTicks = 15;
mercy = Math.min(100, mercy + 50);
message = "* You reasoned with " + enemy.getName() + "! Mercy +50%.";
state = 2;
} else if (selectedBtn == 2) { // ITEM
SoulboundMod.playerHp = Math.min(SoulboundMod.playerMaxHp, SoulboundMod.playerHp + 10f);
message = "* You ate a Dark Candy! Recovered 10 HP.";
state = 2;
} else if (selectedBtn == 3) { // MERCY
if (mercy >= 100) {
enemy.setDead();
mc.displayGuiScreen(null);
return;
}
message = "* " + enemy.getName() + "'s name isn't yellow yet! (ACT first)";
state = 2;
}
}
private void startEnemyTurn() {
state = 1;
dodgeTimer = 0;
bullets.clear();
soulX = width / 2f - 4;
soulY = height / 2f - 15;
message = "* Dodge the attack!";
}
@Override
public boolean doesGuiPauseGame() {
return true;
}
}
