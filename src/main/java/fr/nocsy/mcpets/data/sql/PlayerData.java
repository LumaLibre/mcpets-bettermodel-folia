package fr.nocsy.mcpets.data.sql;

import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class PlayerData {

    @Getter
    private static final ConcurrentHashMap<UUID, PlayerData> registeredData = new ConcurrentHashMap<>();

    @Getter
    @Setter
    private ConcurrentHashMap<String, String> mapOfRegisteredNames = new ConcurrentHashMap<>();
    @Getter
    @Setter
    private ConcurrentHashMap<String, String> mapOfRegisteredInventories = new ConcurrentHashMap<>();
    @Getter
    @Setter
    private ConcurrentHashMap<String, String> mapOfRegisteredPetStats = new ConcurrentHashMap<>();

    @Getter
    @Setter
    private volatile String lastActivePet;
    private final AtomicLong saveRevision = new AtomicLong();

    @Setter
    @Getter
    private UUID uuid;

    private static final String ACTIVE_PET_SKIN_DELIMITER = ":";
    private static final String ACTIVE_PETS_DELIMITER = ",";

    private PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    private PlayerData() {
    }

    public static boolean isRegistered(UUID player) {
        return registeredData.containsKey(player);
    }

    public static PlayerData get(UUID owner) {

        final PlayerData registered = registeredData.get(owner);
        if (registered != null) {
            return registered;
        }

        final PlayerData data = new PlayerData(owner);
        if (!GlobalConfig.getInstance().isDatabaseSupport()) {
            PlayerDataNoDatabase pdn = PlayerDataNoDatabase.get(owner);
            data.setMapOfRegisteredNames(pdn.mapOfRegisteredNames);
            data.setMapOfRegisteredInventories(pdn.mapOfRegisteredInventories);
            data.setLastActivePet(pdn.getLastActivePet());
        }

        final PlayerData existing = registeredData.putIfAbsent(owner, data);
        return existing != null ? existing : data;
    }

    public static PlayerData getEmpty(UUID owner) {
        PlayerData data = new PlayerData();
        data.setUuid(owner);
        return data;
    }

    public static String encodeActivePet(String petId, String skinPathId) {
        if (petId == null)
            petId = "";
        return (skinPathId == null || skinPathId.isEmpty())
                ? petId
                : petId + ACTIVE_PET_SKIN_DELIMITER + skinPathId;
    }

    public static String decodeActivePetId(String value) {
        if (value == null)
            return null;
        int idx = value.indexOf(ACTIVE_PET_SKIN_DELIMITER);
        return idx < 0 ? value : value.substring(0, idx);
    }

    public static String decodeActiveSkinId(String value) {
        if (value == null)
            return null;
        int idx = value.indexOf(ACTIVE_PET_SKIN_DELIMITER);
        return idx < 0 ? null : value.substring(idx + ACTIVE_PET_SKIN_DELIMITER.length());
    }

    public static String encodeActivePets(final Collection<String> pets) {
        return String.join(ACTIVE_PETS_DELIMITER, pets);
    }

    public static List<String> decodeActivePets(final String value) {
        if (value == null || value.isBlank()) return List.of();
        return java.util.Arrays.stream(value.split(ACTIVE_PETS_DELIMITER))
                .map(String::trim)
                .filter(entry -> !entry.isEmpty())
                .toList();
    }

    public static void saveDB() {
        if(GlobalConfig.getInstance().isDatabaseSupport())
            Databases.saveData();
        else {
            registeredData.values().forEach(PlayerData::syncFlatFile);
            PlayerDataNoDatabase.getCacheMap().values().forEach(PlayerDataNoDatabase::save);
        }
    }

    private void syncFlatFile() {
        final PlayerDataNoDatabase pdn = PlayerDataNoDatabase.getCacheMap().get(uuid);
        if (pdn == null) return;
        pdn.setMapOfRegisteredNames(mapOfRegisteredNames);
        pdn.setMapOfRegisteredInventories(mapOfRegisteredInventories);
        pdn.setLastActivePet(lastActivePet);
    }

    public static void reloadAllPlayerData() {
        Databases.loadData();
    }

    /**
     * Register the Pet inventory for future save
     */
    public void setPetInventory(PetInventory petInventory) {
        mapOfRegisteredInventories.put(petInventory.getPetId(), petInventory.serialize());
    }

    public void save() {
        final ConcurrentHashMap<String, String> names = new ConcurrentHashMap<>(mapOfRegisteredNames);
        final ConcurrentHashMap<String, String> inventories = new ConcurrentHashMap<>(mapOfRegisteredInventories);
        final String activePet = lastActivePet;
        final long revision = saveRevision.incrementAndGet();
        final List<String> stats = fr.nocsy.mcpets.data.livingpets.PetStats.getPetStats(uuid).stream()
                .map(fr.nocsy.mcpets.data.livingpets.PetStats::serialize)
                .toList();

        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            fr.nocsy.mcpets.MCPets.getScheduler().runAsync(task ->
                    Databases.savePlayerDataSnapshot(uuid, names, inventories, stats,
                            activePet, revision, saveRevision));
        } else {
            final PlayerDataNoDatabase pdn = PlayerDataNoDatabase.get(uuid);
            fr.nocsy.mcpets.MCPets.getScheduler().runNextTick(task -> {
                if (saveRevision.get() == revision)
                    pdn.saveSnapshot(names, inventories, stats, activePet);
            });
        }
    }

    public static void initAll() {
        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            Databases.loadData();
        }
        else {
            PlayerDataNoDatabase.getCacheMap().values().forEach(PlayerDataNoDatabase::reload);
        }
    }

    public static void remove(UUID uuid) {
        registeredData.remove(uuid);
        PlayerDataNoDatabase.getCacheMap().remove(uuid);
    }

    public static void reloadAll(UUID uuid) {
        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            Databases.loadData(uuid);
        }
        else {
            PlayerDataNoDatabase.get(uuid).reload();
        }
    }

    public void reload() {
        if (!Databases.loadData()) {
            PlayerDataNoDatabase.get(uuid).reload();
        }
    }
}
