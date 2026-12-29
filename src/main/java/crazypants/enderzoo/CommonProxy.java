package crazypants.enderzoo;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

public class CommonProxy {

    public CommonProxy() {}

    public World getClientWorld() {
        return null;
    }

    public EntityPlayer getClientPlayer() {
        return null;
    }

    public void load() {}

    /**
     * Applies the confusion effect to a player. This must only be called from the server side: the client removes
     * potion effects only when the server tells it to, so an effect created on the client never runs out and its
     * timer stops counting down.
     */
    public void setInstantConfusionOnPlayer(EntityPlayer ent, int duration) {
        if (duration <= 0) {
            return;
        }
        ent.addPotionEffect(new PotionEffect(Potion.confusion.getId(), duration, 1, true));
    }

    /**
     * Triggers the portal overlay shown to players caught in a confusion effect. Purely visual, so the base
     * implementation does nothing.
     */
    public void setPortalOverlayOnPlayer(EntityPlayer ent) {}

}
