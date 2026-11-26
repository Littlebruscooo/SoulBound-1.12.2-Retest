package com.soulbound.deltarune.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class HudSoulbound extends Gui {
    private final Minecraft mc = Minecraft.getMinecraft();

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.HOTBAR
                || event.getType() == RenderGameOverlayEvent.ElementType.HEALTH
                || event.getType() == RenderGameOverlayEvent.ElementType.ARMOR
                || event.getType() == RenderGameOverlayEvent.ElementType.FOOD
                || event.getType() == RenderGameOverlayEvent.ElementType.EXPERIENCE) {
            event.setCanceled(true);
            if (event.getType() == RenderGameOverlayEvent.ElementType.HOTBAR) {
                renderCustomHud(event.getResolution());
            }
        }
    }

    private void renderCustomHud(ScaledResolution res) {
        EntityPlayer p = mc.player;
        if (p == null) return;

        int sw = res.getScaledWidth();
        int sh = res.getScaledHeight();

        int boxW = 206;
        int boxH = 46;
        int x = sw / 2 - boxW / 2;
        int y = sh - boxH - 4;

        // Main black & white bordered box
        drawBorderedBox(x, y, boxW, boxH);

        // Name, LV, Yellow HP Bar, HP text
        String name = p.getName().toUpperCase();
        mc.fontRenderer.drawString(name, x + 7, y + 6, 0xFFFFFFFF);
        mc.fontRenderer.drawString("LV " + Math.max(1, p.experienceLevel), x + 92, y + 6, 0xFFFFFFFF);
        mc.fontRenderer.drawString("HP", x + 122, y + 6, 0xFFFFFFFF);

        int hpBarX = x + 137;
        int hpBarW = 34;
        float hpRatio = Math.max(0f, Math.min(1f, p.getHealth() / p.getMaxHealth()));
        drawRect(hpBarX, y + 5, hpBarX + hpBarW, y + 13, 0xFF880000);
        drawRect(hpBarX, y + 5, hpBarX + (int) (hpBarW * hpRatio), y + 13, 0xFFFFFF00);

        String hpText = (int) Math.ceil(p.getHealth()) + "/" + (int) Math.ceil(p.getMaxHealth());
        mc.fontRenderer.drawString(hpText, hpBarX + hpBarW + 3, y + 6, 0xFFFFFFFF);

        // 9 Hotbar slots + Yellow active highlight + Red Heart
        int slotsX = x + 7;
        int slotsY = y + 18;
        for (int i = 0; i < 9; i++) {
            int sx = slotsX + i * 21;
            boolean sel = (p.inventory.currentItem == i);
            int border = sel ? 0xFFFFFF00 : 0xFF555555;
            drawRect(sx, slotsY, sx + 19, slotsY + 19, border);
            drawRect(sx + 1, slotsY + 1, sx + 18, slotsY + 18, 0xFF000000);

            ItemStack stack = p.inventory.mainInventory.get(i);
            if (!stack.isEmpty()) {
                renderItem(stack, sx + 2, slotsY + 2);
            }
            if (sel) {
                drawHeart(sx - 2, slotsY - 2);
            }
        }

        // Bottom orange EXP bar
        int expY = y + 40;
        drawRect(x + 7, expY, x + boxW - 7, expY + 3, 0xFF332211);
        drawRect(x + 7, expY, x + 7 + (int) ((boxW - 14) * p.experience), expY + 3, 0xFFFF8822);

        // Offhand box (left)
        int offX = x - 28;
        int offY = y + 20;
        drawBorderedBox(offX, offY, 24, 26);
        ItemStack offhand = p.getHeldItemOffhand();
        if (!offhand.isEmpty()) {
            renderItem(offhand, offX + 4, offY + 5);
        }

        // XP level box (right)
        int xpX = x + boxW + 4;
        drawBorderedBox(xpX, offY, 24, 26);
        String lvl = String.valueOf(p.experienceLevel);
        mc.fontRenderer.drawString(lvl, xpX + 12 - mc.fontRenderer.getStringWidth(lvl) / 2, offY + 6, 0xFF55FF55);
        drawRect(xpX + 4, offY + 18, xpX + 20, offY + 21, 0xFF224422);
        drawRect(xpX + 4, offY + 18, xpX + 4 + (int) (16 * p.experience), offY + 21, 0xFF55FF55);
    }

    private void drawBorderedBox(int x, int y, int w, int h) {
        drawRect(x, y, x + w, y + h, 0xFFFFFFFF);
        drawRect(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF000000);
    }

    private void renderItem(ItemStack stack, int x, int y) {
        GlStateManager.pushMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        mc.getRenderItem().renderItemOverlays(mc.fontRenderer, stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    public static void drawHeart(int x, int y) {
        int c = 0xFFFF0000;
        drawRect(x + 1, y, x + 3, y + 1, c);
        drawRect(x + 5, y, x + 7, y + 1, c);
        drawRect(x, y + 1, x + 8, y + 4, c);
        drawRect(x + 1, y + 4, x + 7, y + 5, c);
        drawRect(x + 2, y + 5, x + 6, y + 6, c);
        drawRect(x + 3, y + 6, x + 5, y + 7, c);
    }
}
