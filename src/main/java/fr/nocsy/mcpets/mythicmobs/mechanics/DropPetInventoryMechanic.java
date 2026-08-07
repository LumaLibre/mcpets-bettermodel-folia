package fr.nocsy.mcpets.mythicmobs.mechanics;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import fr.nocsy.mcpets.data.inventories.PetInventoryHolder;

import io.lumine.mythic.bukkit.BukkitAdapter;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.core.skills.SkillMechanic;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.core.utils.annotations.MythicMechanic;
import io.lumine.mythic.bukkit.events.MythicMechanicLoadEvent;

@MythicMechanic(
        name = "dropPetInventory"
)
public class DropPetInventoryMechanic extends SkillMechanic implements ITargetedEntitySkill {

    public DropPetInventoryMechanic(MythicMechanicLoadEvent event) {
        super(event.getContainer().getManager(), event.getContainer().getFile());
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata data, AbstractEntity target) {
        AbstractEntity ent = data.getCaster().getEntity();
        final org.bukkit.entity.Entity caster = ent.getBukkitEntity();

        Pet pet = Pet.getFromEntity(caster);
        if (pet == null) return SkillResult.CONDITION_FAILED;

        MCPets.getScheduler().runAtEntity(caster, task -> {
            try {
                PetInventory petInventory = PetInventory.get(pet);
                if (petInventory != null) {
                    Inventory inv = petInventory.getInventory();
                    final org.bukkit.Location loc = caster.getLocation();
                    for (ItemStack item : inv.getContents()) {
                        if (item == null) continue;
                        loc.getWorld().dropItemNaturally(loc, item.clone());
                    }
                    petInventory.setInventory(new PetInventoryHolder(inv.getSize(), PetInventoryHolder.Type.PET_INVENTORY_MENU).getInventory());
                }
            } catch (Exception ex) {
                MCPets.getLog().log(java.util.logging.Level.SEVERE, "Failed to drop pet inventory", ex);
            }
        });

        return SkillResult.SUCCESS;
    }

}
