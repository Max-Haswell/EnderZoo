package crazypants.enderzoo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Minecraft removes a potion effect only on the server (see {@code EntityLivingBase#updatePotionEffects}, where the
 * removal is guarded by {@code !worldObj.isRemote}). An effect that was created on the client - by this mod, by another
 * mod, or by a vanilla hook that also runs on the client - therefore stays in the effect list forever: its timer runs
 * out and freezes, and the HUD keeps showing it. The client cannot tick such an effect away, so finished effects of the
 * local player are dropped here.
 */
public class ClientPotionEffectFix {

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null || player.worldObj == null) {
            return;
        }
        List<PotionEffect> effects = new ArrayList<PotionEffect>(player.getActivePotionEffects());
        for (PotionEffect effect : effects) {
            if (effect.getDuration() <= 0) {
                player.removePotionEffect(effect.getPotionID());
            }
        }
    }

}
