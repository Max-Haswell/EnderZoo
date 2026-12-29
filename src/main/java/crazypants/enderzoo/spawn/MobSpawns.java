package crazypants.enderzoo.spawn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.biome.BiomeGenBase;

import cpw.mods.fml.common.registry.EntityRegistry;
import crazypants.enderzoo.Log;
import crazypants.enderzoo.config.Config;
import crazypants.enderzoo.config.SpawnConfig;
import crazypants.enderzoo.spawn.impl.SpawnEntry;

public final class MobSpawns {

    public static final MobSpawns instance = new MobSpawns();

    private final List<ISpawnEntry> spawnEntries = new ArrayList<ISpawnEntry>();
    private final Map<String, List<ISpawnEntry>> entriesByMobName = new HashMap<String, List<ISpawnEntry>>();

    private MobSpawns() {}

    public void loadSpawnConfig() {
        // The config can be reloaded at runtime, so start from a clean slate to avoid duplicate entries
        clear();
        List<SpawnEntry> entries = SpawnConfig.loadSpawnConfig();
        if (entries != null) {
            Log.info("Applying " + entries.size() + " spawn entries from config.");
            for (SpawnEntry entry : entries) {
                addSpawn(entry);
            }
        } else {
            Log.info("No spawn entries found in config.");
        }

    }

    private void clear() {
        spawnEntries.clear();
        entriesByMobName.clear();
    }

    public void addSpawn(ISpawnEntry entry) {

        if (entry == null) {
            return;
        }

        @SuppressWarnings("unchecked")
        Class<? extends EntityLiving> clz = (Class<? extends EntityLiving>) EntityList.stringToClassMapping
                .get(entry.getMobName());
        if (clz == null) {
            Log.warn("Skipping spawn entry " + entry.getId() + " as mob " + entry.getMobName() + " is not registered");
            return;
        }

        spawnEntries.add(entry);
        List<ISpawnEntry> entriesForMob = entriesByMobName.get(entry.getMobName());
        if (entriesForMob == null) {
            entriesForMob = new ArrayList<ISpawnEntry>();
            entriesByMobName.put(entry.getMobName(), entriesForMob);
        }
        entriesForMob.add(entry);

        if (entry.isRemove()) {
            if (isPrintDetail()) {
                // yeah, I know I could print them as debug messages but that is more painful to change...
                Log.info(
                        "MobSpawns.addSpawn: Removing spawns defined in entry: " + entry + " for biomes: "
                                + getBiomeNames(entry.getFilters()));
            }
            for (IBiomeFilter filter : entry.getFilters()) {
                EntityRegistry.removeSpawn(clz, entry.getCreatureType(), filter.getMatchedBiomes());
            }
            return;
        }

        if (isPrintDetail()) {
            Log.info(
                    "MobSpawns.addSpawn: Adding spawns defined in entry: " + entry + " for biomes: "
                            + getBiomeNames(entry.getFilters()));
        }
        for (IBiomeFilter filter : entry.getFilters()) {
            EntityRegistry.addSpawn(
                    clz,
                    entry.getRate(),
                    entry.getMinGroupSize(),
                    entry.getMaxGroupSize(),
                    entry.getCreatureType(),
                    filter.getMatchedBiomes());
        }

    }

    private static boolean isPrintDetail() {
        // Read the config on demand so changes made via the config gui are picked up without a restart
        return Config.spawnConfigPrintDetailedOutput;
    }

    private static String getBiomeNames(Collection<IBiomeFilter> filters) {
        StringBuilder sb = new StringBuilder();
        for (IBiomeFilter filter : filters) {
            BiomeGenBase[] biomes = filter.getMatchedBiomes();
            if (biomes == null) {
                continue;
            }
            for (BiomeGenBase biome : biomes) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(biome == null ? "null" : biome.biomeName);
            }
        }
        return sb.toString();
    }

    public Collection<ISpawnEntry> getEntries() {
        return Collections.unmodifiableCollection(spawnEntries);
    }

    /**
     * @return the spawn entries registered for the given (registered) mob name, never null
     */
    public Collection<ISpawnEntry> getEntriesFor(String mobName) {
        if (mobName == null) {
            return Collections.emptyList();
        }
        List<ISpawnEntry> res = entriesByMobName.get(mobName);
        if (res == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(res);
    }

}
