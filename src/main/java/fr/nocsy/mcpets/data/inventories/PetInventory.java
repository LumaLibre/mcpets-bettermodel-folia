package fr.nocsy.mcpets.data.inventories;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.sql.PlayerData;
import fr.nocsy.mcpets.utils.BukkitSerialization;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PetInventory {

    @Getter
    private static final Map<UUID, Map<String, PetInventory>> petInventories = new ConcurrentHashMap<>();

    @Getter
    private Inventory inventory;

    private final Pet pet;

    /**
     * Constructor
     * Inventory can either be forced or created automatically using null
     */
    private PetInventory(Pet pet, @Nullable Inventory premadeInventory, UUID owner) {
        if (pet == null)
            throw new NullPointerException("Pet can not be null.");
        this.pet = pet;
        this.pet.setOwner(owner);

        String title = Language.PET_INVENTORY_TITLE.getMessageFormatted(new FormatArg("%pet%", pet.getIcon().getItemMeta().getDisplayName()));

        this.inventory = new PetInventoryHolder(pet.getInventorySize(), title, PetInventoryHolder.Type.PET_INVENTORY_MENU).getInventory();
        if (premadeInventory != null) {
            if (premadeInventory.getContents().length <= inventory.getContents().length)
                inventory.setContents(premadeInventory.getContents());
            else {
                for(ItemStack it : premadeInventory.getContents()) {
                    if (it != null)
                        inventory.addItem(it);
                }
            }
        }

        petInventories.computeIfAbsent(pet.getOwner(), ignored -> new ConcurrentHashMap<>())
                .put(pet.getId(), this);
    }

    public static void removePlayer(UUID owner) {
        petInventories.remove(owner);
    }

    public static PetInventory get(UUID owner, String petId) {
        Pet pet = Pet.getFromId(petId);
        if (pet == null)
            return null;
        pet.setOwner(owner);
        return get(pet);
    }

    /**
     * Get the corresponding pet inventory of the said pet
     * null if the pet has no owner
     */
    public static PetInventory get(Pet pet) {
        if (pet.getOwner() == null)
            return null;
        if (pet.getInventorySize() <= 0)
            return null;
        final Map<String, PetInventory> registeredMap = petInventories.get(pet.getOwner());
        if (registeredMap != null
                && registeredMap.get(pet.getId()) != null
                && registeredMap.get(pet.getId()).getInventory().getSize() == pet.getInventorySize()) {
            return registeredMap.get(pet.getId());
        }

        Inventory inv = null;
        if (registeredMap != null && registeredMap.get(pet.getId()) != null) {
            inv = registeredMap.get(pet.getId()).getInventory();
        }
        if (inv != null) return new PetInventory(pet, inv, pet.getOwner());

        final PlayerData data = PlayerData.get(pet.getOwner());
        final String serialized = data.getMapOfRegisteredInventories().get(pet.getId());
        if (serialized != null) {
            try {
                final PetInventory restored = unserialize(pet.getId() + ";" + serialized, pet.getOwner());
                if (restored != null) return restored;
            } catch (final IllegalArgumentException ignored) {
                // Fall through to a fresh inventory when persisted data is invalid.
            }
        }
        return new PetInventory(pet, null, pet.getOwner());
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
        PlayerData pd = PlayerData.get(pet.getOwner());
        pd.setPetInventory(this);
    }

    /**
     * Unserialize the pet inventory from the DB
     * associate it to the said owner
     */
    public static PetInventory unserialize(String serialized, @NotNull UUID owner) {
        String[] data = serialized.split(";");
        if (data.length != 2)
            throw new IllegalArgumentException("Serialized doesn't match the data format : " + serialized);
        String petId = data[0];

        Pet pet = Pet.getFromId(petId);
        if (pet == null)
            return null;

        if (pet.getInventorySize() <= 0)
            return null;

        pet.setOwner(owner);
        String serializedInventory = data[1];
        try {
            Inventory inventory = unserializeInventory(serializedInventory);
            return new PetInventory(pet, inventory, owner);
        }
        catch(IOException ex) {
            return null;
        }
    }

    /**
     * Serialize the pet inventory formatted for the DB
     */
    public String serialize() {
        return serializeInventory();
    }

    /**
     * Open the inventory to the said player
     * and add the tracing metadata
     */
    public void open(Player p) {
        MCPets.getScheduler().runAtEntityLater(p, () -> {
            p.openInventory(inventory);
            MCPets.getScheduler().runAtEntityLater(p, () -> {
                p.setMetadata("MCPets;petInventory", new FixedMetadataValue(MCPets.getInstance(), pet.getId()));
            }, 2L);
        }, 2L);
    }

    /**
     * Close the inventory of the said player, removes the metadata
     * and save the inventory in the DB
     */
    public void close(Player p) {
        p.setMetadata("MCPets;petInventory", new FixedMetadataValue(MCPets.getInstance(), null));
        final PlayerData data = PlayerData.get(p.getUniqueId());
        data.setPetInventory(this);
        data.save();
    }

    /**
     * Get the PetInventory related to the player looking at
     * a certain inventory
     */
    public static PetInventory fromCurrentView(Player p) {
        if (p.hasMetadata("MCPets;petInventory")) {
            if (!p.getMetadata("MCPets;petInventory").isEmpty() &&
                p.getMetadata("MCPets;petInventory").getFirst() != null &&
                p.getMetadata("MCPets;petInventory").getFirst().value() instanceof String)
            {
                String petId = (String)p.getMetadata("MCPets;petInventory").getFirst().value();
                UUID owner = p.getUniqueId();
                Map<String, PetInventory> map = petInventories.get(owner);
                if (map != null) {
                    return map.get(petId);
                }
            }
        }

        return null;
    }

    /**
     * Serialize the inventory only
     */
    private String serializeInventory() {
        return BukkitSerialization.toBase64(this.inventory);
    }

    /**
     * Unserialize the inventory only
     */
    private static Inventory unserializeInventory(String serialized) throws IOException {
        return BukkitSerialization.fromBase64(serialized);
    }

    /**
     * Get the pet ID
     */
    public String getPetId() {
        return pet.getId();
    }
}
