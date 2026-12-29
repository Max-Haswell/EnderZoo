package crazypants.enderzoo.entity.render;

import net.minecraft.client.renderer.entity.RenderCreeper;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.ResourceLocation;

import crazypants.enderzoo.config.Config;

public class RenderConcussionCreeper extends RenderCreeper {

    private ResourceLocation creeperTextures;
    private boolean oldTexture;

    /**
     * Resolved on use instead of when the class is loaded, so switching the old texture in the config GUI does not
     * require a restart.
     */
    private void resolveTexture() {
        if (creeperTextures == null || oldTexture != Config.concussionCreeperOldTexture) {
            oldTexture = Config.concussionCreeperOldTexture;
            creeperTextures = new ResourceLocation(
                    "enderzoo:" + (oldTexture ? "entity/old/" : "entity/") + "concussionCreeper.png");
        }
    }

    /**
     * Returns the location of an entity's texture. Doesn't seem to be called unless you call Render.bindEntityTexture.
     */
    @Override
    protected ResourceLocation getEntityTexture(EntityCreeper p_110775_1_) {
        resolveTexture();
        return creeperTextures;
    }
}
