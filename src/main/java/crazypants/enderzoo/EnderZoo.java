package crazypants.enderzoo;

import static crazypants.enderzoo.EnderZoo.MODID;
import static crazypants.enderzoo.EnderZoo.MOD_NAME;
import static crazypants.enderzoo.EnderZoo.VERSION;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import crazypants.enderzoo.charge.BlockConcussionCharge;
import crazypants.enderzoo.charge.BlockConfusingCharge;
import crazypants.enderzoo.charge.BlockEnderCharge;
import crazypants.enderzoo.config.Config;
import crazypants.enderzoo.enchantment.Enchantments;
import crazypants.enderzoo.entity.MobInfo;
import crazypants.enderzoo.item.ItemConfusingDust;
import crazypants.enderzoo.item.ItemEnderFragment;
import crazypants.enderzoo.item.ItemForCreativeMenuIcon;
import crazypants.enderzoo.item.ItemGuardiansBow;
import crazypants.enderzoo.item.ItemSpawnEgg;
import crazypants.enderzoo.item.ItemWitheringDust;
import crazypants.enderzoo.spawn.MobSpawnEventHandler;
import crazypants.enderzoo.spawn.MobSpawns;

@Mod(
        modid = MODID,
        name = MOD_NAME,
        version = VERSION,
        dependencies = "required-after:Forge@10.13.0.1150,)",
        guiFactory = "crazypants.enderzoo.config.ConfigFactoryEnderZoo")
public class EnderZoo {

    public static final String MODID = "EnderZoo";
    public static final String MOD_NAME = "Ender Zoo";
    public static final String VERSION = "GRADLETOKEN_VERSION";

    /** FML reserves the entity ids 1-254 for global registrations */
    private static final int MAX_ENTITY_ID = 255;

    @Instance(MODID)
    public static EnderZoo instance;

    @SidedProxy(clientSide = "crazypants.enderzoo.ClientProxy", serverSide = "crazypants.enderzoo.CommonProxy")
    public static CommonProxy proxy;

    public static ItemSpawnEgg itemSpawnEgg;
    public static ItemWitheringDust itemWitheringDust;
    public static ItemConfusingDust itemConfusingDust;
    public static ItemEnderFragment itemEnderFragment;
    public static ItemForCreativeMenuIcon itemForCreativeMenuIcon;
    public static ItemGuardiansBow itemGuardiansBow;

    public static BlockConfusingCharge blockConfusingCharge;
    public static BlockEnderCharge blockEnderCharge;
    public static BlockConcussionCharge blockConcussionCharge;

    public static MobSpawnEventHandler spawnEventHandler;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {

        itemForCreativeMenuIcon = ItemForCreativeMenuIcon.create();

        Config.load(event);

        // Enchantments are registered here and not in postInit: other mods look enchantments up by name while they build
        // their own content (Ender IO parses its enchanter recipes in its own postInit, which runs before ours), and at
        // that point an enchantment created in our postInit does not exist yet. That produced
        // "Could not find enchantment with name enchantment.enderzoo.witherArrow" warnings and no enchanter recipe.
        Enchantments.getInstance();

        for (MobInfo mob : MobInfo.VALUES) {
            registerEntity(mob);
        }
        itemSpawnEgg = ItemSpawnEgg.create();
        itemWitheringDust = ItemWitheringDust.create();
        itemConfusingDust = ItemConfusingDust.create();
        itemEnderFragment = ItemEnderFragment.create();
        itemGuardiansBow = ItemGuardiansBow.create();

        if (Config.confusingChargeEnabled || Config.enderChargeEnabled || Config.concussionChargeEnabled) {
            // The primed charge entity and its explosion packet are shared by all three charge blocks
            BlockConfusingCharge.registerSharedParts();
        }
        if (Config.confusingChargeEnabled) {
            blockConfusingCharge = BlockConfusingCharge.create();
        }
        if (Config.enderChargeEnabled) {
            blockEnderCharge = BlockEnderCharge.create();
        }
        if (Config.concussionChargeEnabled) {
            blockConcussionCharge = BlockConcussionCharge.create();
        }

        FMLInterModComms.sendMessage("Waila", "register", "crazypants.enderzoo.waila.WailaCompat.load");
    }

    private void registerEntity(MobInfo mob) {
        if (!mob.isEnabled()) {
            return;
        }

        // FML only hands out ids 1-254, so anything outside of that range cannot be used as a fixed id
        int configuredId = mob.getConfiguredEntityId();
        if (configuredId > 0) {
            if (configuredId >= MAX_ENTITY_ID) {
                Log.warn(
                        "The configured entity id "
                                + configuredId
                                + " for "
                                + mob.getName()
                                + " is outside of the usable range (1-254) and will be ignored");
            } else {
                try {
                    doRegisterEntity(mob, configuredId);
                    Log.info("Registered " + mob.getName() + " with the configured entity id " + configuredId);
                    return;
                } catch (IllegalArgumentException e) {
                    Log.error(
                            "The configured entity id "
                                    + configuredId
                                    + " for "
                                    + mob.getName()
                                    + " is already in use, falling back to an automatically assigned id: "
                                    + e);
                }
            }
        }

        int entityID = EntityRegistry.findGlobalUniqueEntityId();
        doRegisterEntity(mob, entityID);
        Log.info(
                "Registered "
                        + mob.getName()
                        + " with the automatically assigned entity id "
                        + entityID
                        + ". Set its entity id in the config to keep the id stable across mod list changes.");
    }

    private void doRegisterEntity(MobInfo mob, int entityID) {
        EntityRegistry.registerGlobalEntityID(
                mob.getClz(),
                mob.getName(),
                entityID,
                mob.getEggBackgroundColor(),
                mob.getEggForegroundColor());
        EntityRegistry.registerModEntity(mob.getClz(), mob.getName(), entityID, this, 64, 3, true);
    }

    @EventHandler
    public void load(FMLInitializationEvent event) {
        instance = this;
        proxy.load();
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {

        // The enchantments are already registered in preInit, see the comment there
        MobSpawns.instance.loadSpawnConfig();
        addRecipes();

        // Always registered: the handler also applies the dimension exclusions of the spawn config, which have nothing
        // to do with the difficulty modifiers (those check their own config flags).
        spawnEventHandler = new MobSpawnEventHandler();
        spawnEventHandler.init();

    }

    private void addRecipes() {
        if (!Loader.isModLoaded("dreamcraft")) {
            if (Config.confusingChargeEnabled || Config.enderChargeEnabled || Config.concussionChargeEnabled) {
                // Vanilla sand is not part of the ore dictionary, but the charge recipes below use the "sand" entry.
                // Register it once (and only if one of those recipes will actually be added) instead of on every recipe.
                OreDictionary.registerOre("sand", new ItemStack(Blocks.sand, 1, OreDictionary.WILDCARD_VALUE));
            }
            if (Config.confusingChargeEnabled) {
                ItemStack cc = new ItemStack(blockConfusingCharge);
                GameRegistry.addRecipe(
                        new ShapedOreRecipe(
                                cc,
                                "csc",
                                "sgs",
                                "csc",
                                'c',
                                itemConfusingDust,
                                's',
                                "sand",
                                'g',
                                Items.gunpowder));
            }
            if (Config.enderChargeEnabled) {
                ItemStack cc = new ItemStack(blockEnderCharge);
                GameRegistry.addRecipe(
                        new ShapedOreRecipe(
                                cc,
                                "csc",
                                "sgs",
                                "csc",
                                'c',
                                itemEnderFragment,
                                's',
                                "sand",
                                'g',
                                Items.gunpowder));
            }
            if (Config.concussionChargeEnabled) {
                ItemStack cc = new ItemStack(blockConcussionCharge);
                GameRegistry.addRecipe(
                        new ShapedOreRecipe(
                                cc,
                                "eee",
                                "sgs",
                                "ccc",
                                'c',
                                itemConfusingDust,
                                'e',
                                itemEnderFragment,
                                's',
                                "sand",
                                'g',
                                Items.gunpowder));
            }
        }
        GameRegistry.addShapedRecipe(new ItemStack(Items.ender_pearl), " f ", "fff", " f ", 'f', itemEnderFragment);

    }

}
