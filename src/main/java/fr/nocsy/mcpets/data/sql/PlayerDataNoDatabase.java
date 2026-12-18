package fr.nocsy.mcpets.data.sql;

import fr.nocsy.mcpets.data.config.AbstractConfig;
import fr.nocsy.mcpets.data.livingpets.PetStats;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataNoDatabase extends AbstractConfig {

    @Getter
    private static final ConcurrentHashMap<UUID, PlayerDataNoDatabase> cacheMap = new ConcurrentHashMap<>();
    @Getter
    private final UUID uuid;
    @Getter
    @Setter
    public volatile ConcurrentHashMap<String, String> mapOfRegisteredNames = new ConcurrentHashMap<>();
    @Getter
    @Setter
    public volatile ConcurrentHashMap<String, String> mapOfRegisteredInventories = new ConcurrentHashMap<>();
    @Getter
    @Setter
    private volatile String lastActivePet;

    private PlayerDataNoDatabase(UUID uuid) {
        this.uuid = uuid;
        init();
        save();
    }

    public static PlayerDataNoDatabase get(UUID owner) {
        final PlayerDataNoDatabase cached = cacheMap.get(owner);
        if (cached != null)
            return cached;

        final PlayerDataNoDatabase pdn = new PlayerDataNoDatabase(owner);
        final PlayerDataNoDatabase existing = cacheMap.putIfAbsent(owner, pdn);
        return existing != null ? existing : pdn;
    }

    public void init() {
        super.init("PlayerData", uuid.toString() + ".yml");

        if (getConfig().get("Names") == null)
            getConfig().set("Names", new ArrayList<String>());
        if (getConfig().get("Inventories") == null)
            getConfig().set("Inventories", new ArrayList<String>());
        if (getConfig().get("PetStats") == null)
            getConfig().set("PetStats", new ArrayList<String>());
        if (getConfig().get("LastActivePet") == null)
            getConfig().set("LastActivePet", "");

        reload();
    }

    @Override
    public void save() {
        final List<String> stats = PetStats.getPetStats(uuid).stream()
                .map(PetStats::serialize)
                .toList();
        saveWithStats(stats);
    }

    public void saveSnapshot(final ConcurrentHashMap<String, String> names,
                             final ConcurrentHashMap<String, String> inventories,
                             final List<String> serializedStats,
                             final String activePet) {
        mapOfRegisteredNames = names;
        mapOfRegisteredInventories = inventories;
        lastActivePet = activePet;
        saveWithStats(serializedStats);
    }

    private void saveWithStats(final List<String> serializedStats) {

        ArrayList<String> serializedNamesMap = new ArrayList<>();

        for (String id : mapOfRegisteredNames.keySet()) {
            String name = mapOfRegisteredNames.get(id);
            String seria = id + ";" + name;
            serializedNamesMap.add(seria);
        }

        getConfig().set("Names", serializedNamesMap);

        ArrayList<String> serializedInventoriesMap = new ArrayList<>();
        for (final var entry : mapOfRegisteredInventories.entrySet()) {
            serializedInventoriesMap.add(entry.getKey() + ";" + entry.getValue());
        }

        getConfig().set("Inventories", serializedInventoriesMap);


        getConfig().set("PetStats", new ArrayList<>(serializedStats));

        getConfig().set("LastActivePet", lastActivePet);
        super.save();
    }

    @Override
    public void reload() {
        // Unserialize the pet stats first, coz it influences the inventories
        PetStats.remove(uuid);
        for (String seria : getConfig().getStringList("PetStats")) {
            PetStats stats = PetStats.unserialize(seria);
            if (stats == null)
                continue;
            stats.launchTimers();
            PetStats.register(stats);
        }

        // Unserialize the names
        mapOfRegisteredNames.clear();
        for (String seria : getConfig().getStringList("Names")) {
            String[] table = seria.split(";");
            String id = table[0];
            String name = table[1];

            mapOfRegisteredNames.put(id, name);
        }

        // Unserialize the inventories
        mapOfRegisteredInventories.clear();
        for (String seria : getConfig().getStringList("Inventories")) {
            String[] table = seria.split(";");
            String id = table[0];
            String seriaInventory = table[1];

            mapOfRegisteredInventories.put(id, seriaInventory);
        }
        lastActivePet = getConfig().getString("LastActivePet");
    }
}
