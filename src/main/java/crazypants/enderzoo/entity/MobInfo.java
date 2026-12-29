package crazypants.enderzoo.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;

import crazypants.enderzoo.config.Config;

/**
 * Per mob registration data. Health and attack damage are read from the config when the mob is spawned (and not copied
 * into the enum when the class is loaded), so a value changed through the config GUI applies to newly spawned mobs
 * without a game restart.
 */
public enum MobInfo {

    ENDERMINY(EntityEnderminy.class, EntityEnderminy.NAME, EntityEnderminy.EGG_BG_COL, EntityEnderminy.EGG_FG_COL,
            Config.enderminyEnabled, Config.enderminyEntityId),
    CONCUSSION_CREEPER(EntityConcussionCreeper.class, EntityConcussionCreeper.NAME, EntityConcussionCreeper.EGG_BG_COL,
            EntityConcussionCreeper.EGG_FG_COL, Config.concussionCreeperEnabled, Config.concussionCreeperEntityId),
    FALLEN_KNIGHT(EntityFallenKnight.class, EntityFallenKnight.NAME, EntityFallenKnight.EGG_BG_COL,
            EntityFallenKnight.EGG_FG_COL, Config.fallenKnightEnabled, Config.fallenKnightEntityId),
    FALLEN_MOUNT(EntityFallenMount.class, EntityFallenMount.NAME, EntityFallenMount.EGG_BG_COL,
            EntityFallenMount.EGG_FG_COL, Config.fallenMountEnabled, Config.fallenMountEntityId),
    WITHER_WITCH(EntityWitherWitch.class, EntityWitherWitch.NAME, EntityWitherWitch.EGG_BG_COL,
            EntityWitherWitch.EGG_FG_COL, Config.witherWitchEnabled, Config.witherWitchEntityId),
    WITHER_CAT(EntityWitherCat.class, EntityWitherCat.NAME, EntityWitherCat.EGG_BG_COL, EntityWitherCat.EGG_FG_COL,
            Config.witherCatEnabled, Config.witherCatEntityId),
    DIRE_WOLF(EntityDireWolf.class, EntityDireWolf.NAME, EntityDireWolf.EGG_BG_COL, EntityDireWolf.EGG_FG_COL,
            Config.direWolfEnabled, Config.direWolfEntityId),
    DIRE_SLIME(EntityDireSlime.class, EntityDireSlime.NAME, EntityDireSlime.EGG_BG_COL, EntityDireSlime.EGG_FG_COL,
            Config.direSlimeEnabled, Config.direSlimeEntityId);

    public static final MobInfo[] VALUES = values();

    final Class<? extends EntityLiving> clz;
    final String name;
    final int bgCol;
    final int fgCol;
    final boolean enabled;
    final int configuredEntityId;

    private MobInfo(Class<? extends EntityLiving> clz, String name, int bgCol, int fgCol, boolean enabled,
            int configuredEntityId) {
        this.clz = clz;
        this.name = name;
        this.bgCol = bgCol;
        this.fgCol = fgCol;
        this.enabled = enabled;
        this.configuredEntityId = configuredEntityId;
    }

    public Class<? extends EntityLiving> getClz() {
        return clz;
    }

    public String getName() {
        return name;
    }

    public int getEggBackgroundColor() {
        return bgCol;
    }

    public int getEggForegroundColor() {
        return fgCol;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * @return the entity id configured by the user, or a value {@code <= 0} if the id should be assigned automatically
     */
    public int getConfiguredEntityId() {
        return configuredEntityId;
    }

    public double getMaxHealth() {
        switch (this) {
            case ENDERMINY:
                return Config.enderminyHealth;
            case CONCUSSION_CREEPER:
                return Config.concussionCreeperHealth;
            case FALLEN_KNIGHT:
                return Config.fallenKnightHealth;
            case FALLEN_MOUNT:
                return Config.fallenMountHealth;
            case WITHER_WITCH:
                return Config.witherWitchHealth;
            case WITHER_CAT:
                return Config.witherCatHealth;
            case DIRE_WOLF:
                return Config.direWolfHealth;
            case DIRE_SLIME:
                return Config.direSlimeHealth;
        }
        return 20;
    }

    public double getAttackDamage() {
        switch (this) {
            case ENDERMINY:
                return Config.enderminyAttackDamage;
            // The creeper and the witch do not use a melee damage value, this is a placeholder as before
            case CONCUSSION_CREEPER:
                return 4;
            case FALLEN_KNIGHT:
                return Config.fallenKnightBaseDamage;
            case FALLEN_MOUNT:
                return Config.fallenMountBaseAttackDamage;
            case WITHER_WITCH:
                return 4;
            case WITHER_CAT:
                return Config.witherCatAttackDamage;
            case DIRE_WOLF:
                return Config.direWolfAttackDamage;
            case DIRE_SLIME:
                return Config.direSlimeAttackDamage;
        }
        return 1;
    }

    public void applyAttributes(EntityLivingBase entity) {
        IAttributeInstance health = entity.getAttributeMap()
                .getAttributeInstance(SharedMonsterAttributes.maxHealth);
        if (health != null) {
            health.setBaseValue(getMaxHealth());
        }
        IAttributeInstance attack = entity.getAttributeMap()
                .getAttributeInstance(SharedMonsterAttributes.attackDamage);
        if (attack != null) {
            attack.setBaseValue(getAttackDamage());
        }
    }

}
