package crazypants.enderzoo.enchantment;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import crazypants.enderzoo.config.Config;

public class EnchantmentWitherArrow extends Enchantment {

    protected EnchantmentWitherArrow(int id) {
        super(id, Config.enchantmentWitherArrowWeight, EnumEnchantmentType.bow);
        setName("enderzoo.witherArrow");
    }

    @Override
    public int getMinEnchantability(int p_77321_1_) {
        return Config.enchantmentWitherArrowMinEnchantability;
    }

    @Override
    public int getMaxEnchantability(int p_77317_1_) {
        return Config.enchantmentWitherArrowMaxEnchantability;
    }

    @Override
    public int getMaxLevel() {
        return 1;
    }

    @Override
    public void func_151368_a(EntityLivingBase source, Entity entityHit, int p_151368_3_) {
        if (!(entityHit instanceof EntityLivingBase)) {
            return;
        }
        // Re-applying the effect on every hit keeps resetting its duration: while the target is being hit the timer
        // never reaches zero and the effect looks like it is stuck a few seconds before its end. A new effect is only
        // given to a target that is not withered already, so the countdown stays visible.
        EntityLivingBase target = (EntityLivingBase) entityHit;
        // Only the server may hand out effects. The hook is also reached on the client (mob AI attacks there as well,
        // and a mob with this enchantment on its weapon is what hands the wither effect to the player), and an effect
        // created on the client is never removed by Minecraft - it stays in the effect list with a timer that does not
        // move any more.
        if (target.worldObj == null || target.worldObj.isRemote) {
            return;
        }
        if (Config.enchantmentWitherArrowDuration <= 0 || target.isPotionActive(Potion.wither)) {
            return;
        }
        target.addPotionEffect(new PotionEffect(Potion.wither.getId(), Config.enchantmentWitherArrowDuration));
    }

    // @Override
    // public void func_151367_b(EntityLivingBase entityHit, Entity damageSource, int p_151367_3_) {
    // //other calculate modifier
    // //System.out.println("EnchantmentWitherArrow.func_151367_b: ");
    // }

}
