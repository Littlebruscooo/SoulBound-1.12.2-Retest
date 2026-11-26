package com.soulbound.deltarune;

import com.soulbound.deltarune.client.GuiDeltaruneBattle;
import com.soulbound.deltarune.client.HudSoulbound;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod(modid = SoulboundMod.MODID, name = SoulboundMod.NAME, version = SoulboundMod.VERSION)
public class SoulboundMod {
    public static final String MODID = "soulbound";
    public static final String NAME = "Soulbound Deltarune";
    public static final String VERSION = "1.0.0";

    public static boolean inBattle = false;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
        if (event.getSide().isClient()) {
            MinecraftForge.EVENT_BUS.register(new HudSoulbound());
        }
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (inBattle) return;

        // Player takes no damage outside battle; mob attack triggers battle
        if (event.getEntityLiving() instanceof EntityPlayer) {
            event.setCanceled(true);
            if (event.getSource().getTrueSource() instanceof EntityLivingBase && event.getEntityLiving().world.isRemote) {
                openBattle((EntityLivingBase) event.getSource().getTrueSource());
            }
            return;
        }

        // Player hits a mob -> cancel normal hit and open Deltarune battle
        if (event.getSource().getTrueSource() instanceof EntityPlayer) {
            event.setCanceled(true);
            if (event.getEntityLiving().world.isRemote) {
                openBattle(event.getEntityLiving());
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void openBattle(EntityLivingBase enemy) {
        if (Minecraft.getMinecraft().currentScreen == null && enemy != null && !enemy.isDead) {
            inBattle = true;
            Minecraft.getMinecraft().displayGuiScreen(new GuiDeltaruneBattle(enemy));
        }
    }
}
