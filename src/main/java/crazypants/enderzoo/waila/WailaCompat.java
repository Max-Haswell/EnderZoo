package crazypants.enderzoo.waila;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import crazypants.enderzoo.entity.IEnderZooMob;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaEntityAccessor;
import mcp.mobius.waila.api.IWailaEntityProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

public class WailaCompat implements IWailaEntityProvider {

    private static final WailaCompat INSTANCE = new WailaCompat();

    private static final int MAX_DESC_LINES = 16;

    public static void load(IWailaRegistrar registrar) {
        registrar.registerBodyProvider(INSTANCE, IEnderZooMob.class);
    }

    @Override
    public Entity getWailaOverride(IWailaEntityAccessor accessor, IWailaConfigHandler config) {
        return null; // not used
    }

    @Override
    public List<String> getWailaHead(Entity entity, List<String> currenttip, IWailaEntityAccessor accessor,
            IWailaConfigHandler config) {
        return currenttip; // not used
    }

    @Override
    public List<String> getWailaBody(Entity entity, List<String> currenttip, IWailaEntityAccessor accessor,
            IWailaConfigHandler config) {
        String name = EntityList.getEntityString(entity);
        if (name == null) {
            return currenttip;
        }
        String locKey = "entity." + name + ".desc.";
        // Scan a fixed range instead of stopping at the first missing index, so a gap in the numbering does not cut
        // off the remaining lines of the tooltip
        for (int line = 1; line <= MAX_DESC_LINES; line++) {
            String key = locKey + line;
            String loc = StatCollector.translateToLocal(key);
            if (!key.equals(loc)) {
                currenttip.add(loc);
            }
        }
        return currenttip;
    }

    @Override
    public List<String> getWailaTail(Entity entity, List<String> currenttip, IWailaEntityAccessor accessor,
            IWailaConfigHandler config) {
        return currenttip; // not used
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, Entity ent, NBTTagCompound tag, World world) {
        return null;
    }

}
