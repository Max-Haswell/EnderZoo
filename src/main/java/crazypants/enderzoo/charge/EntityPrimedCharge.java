package crazypants.enderzoo.charge;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public class EntityPrimedCharge extends Entity {

    /**
     * Index of the charge id in the data watcher. Vanilla {@link Entity} already uses the indices 0-4 (0 = flags,
     * 1 = air, 2 = custom name (String), 3 = name always visible, 4 = silent), so using 2 here replaced the custom name
     * with an Integer. Any code that reads or writes the name of the entity (for example Entity.writeToNBT, which
     * writes it on every chunk save) then threw a ClassCastException, and the chunk save was aborted.
     */
    private static final int CHARGE_ID_KEY = 20;

    private int fuse = 80;
    private EntityLivingBase chargePlacedBy;
    private ICharge charge;

    public EntityPrimedCharge(World world) {
        super(world);
        preventEntitySpawning = true;
        setSize(0.98F, 0.98F);
        yOffset = height / 2.0F;
        dataWatcher.addObjectByDataType(CHARGE_ID_KEY, 2);
    }

    public EntityPrimedCharge(ICharge charge, World world, double x, double y, double z, EntityLivingBase placedBy) {
        this(world);
        this.charge = charge;
        setPosition(x, y, z);

        float f = (float) (Math.random() * Math.PI * 2.0D);
        motionX = -((float) Math.sin(f)) * 0.02F;
        motionY = 0.20000000298023224D;
        motionZ = -((float) Math.cos(f)) * 0.02F;
        fuse = 80;
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
        chargePlacedBy = placedBy;
        dataWatcher.updateObject(CHARGE_ID_KEY, charge.getID());
    }

    public int getFuse() {
        return fuse;
    }

    public void setFuse(int fuse) {
        this.fuse = fuse;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public void onUpdate() {

        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY -= 0.03999999910593033D;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.9800000190734863D;
        motionY *= 0.9800000190734863D;
        motionZ *= 0.9800000190734863D;

        if (onGround) {
            motionX *= 0.699999988079071D;
            motionZ *= 0.699999988079071D;
            motionY *= -0.5D;
        }

        if (fuse-- <= 0) {
            setDead();
            if (!worldObj.isRemote) {
                if (charge != null) {
                    charge.explode(this);
                }
            }
            // } else {
            // if(charge != null) {
            // charge.explodeClient(this);
            // }
            // }
        } else {
            worldObj.spawnParticle("smoke", posX, posY + 0.5D, posZ, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound root) {
        root.setInteger("Fuse", fuse);
        if (charge != null) {
            root.setInteger("chargeID", charge.getID());
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound root) {
        // getInteger() also reads the byte tag written by older versions, and it does not wrap around for fuses > 127
        fuse = root.hasKey("Fuse") ? root.getInteger("Fuse") : 80;
        // The key written in writeEntityToNBT is "chargeID". This used to check for "charge", so a primed charge that
        // was saved and loaded again (chunk reload, world restart) lost its charge and never exploded.
        if (root.hasKey("chargeID")) {
            int id = root.getInteger("chargeID");
            getDataWatcher().updateObject(CHARGE_ID_KEY, id);
            charge = ChargeRegister.instance.getCharge(id);
        }
    }

    @Override
    public float getShadowSize() {
        return 0.0F;
    }

    public EntityLivingBase getPlacedBy() {
        return chargePlacedBy;
    }

    public Block getBlock() {
        int id = dataWatcher.getWatchableObjectInt(CHARGE_ID_KEY);
        charge = ChargeRegister.instance.getCharge(id);
        if (charge != null) {
            return charge.getBlock();
        }
        return null;
    }
}
