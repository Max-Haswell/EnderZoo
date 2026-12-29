package crazypants.enderzoo.enchantment;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import crazypants.enderzoo.config.Config;

public class EnchantmentWitherWeapon extends Enchantment {

    protected EnchantmentWitherWeapon(int id) {
        super(id, Config.enchantmentWitherWeaponWeight, EnumEnchantmentType.weapon);
        setName("enderzoo.witherWeapon");

    }

    @Override
    public int getMinEnchantability(int p_77321_1_) {
        return Config.enchantmentWitherWeaponMinEnchantability;
    }

    @Override
    public int getMaxEnchantability(int p_77317_1_) {
        return Config.enchantmentWitherWeaponMaxEnchantability;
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
        if (Config.enchantmentWitherWeaponDuration <= 0 || target.isPotionActive(Potion.wither)) {
            return;
        }
        target.addPotionEffect(new PotionEffect(Potion.wither.getId(), Config.enchantmentWitherWeaponDuration));
    }

}
