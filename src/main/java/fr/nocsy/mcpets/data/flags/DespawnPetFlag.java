package fr.nocsy.mcpets.data.flags;

import java.util.UUID;
import java.util.ArrayList;

import com.tcoded.folialib.wrapper.task.WrappedTask;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.PetDespawnReason;

public class DespawnPetFlag extends AbstractFlag implements StoppableFlag {

    private WrappedTask task;

    public static String NAME = "mcpets-despawn";

    public DespawnPetFlag(final MCPets instance) {
        super(NAME, false, instance);
    }

    @Override
    public void register() {
        super.register();
    }

    @Override
    public void launch() {
        if (getFlag() == null) {
            MCPets.getLog().warning("Flag " + getFlagName() + " couldn't not be launched as it's null. Please contact Nocsy.");
            return;
        }

        MCPets.getLog().info("Starting flag " + getFlagName() + ".");

        task = MCPets.getScheduler().runTimer(() -> {
            if (MCPets.getMythicMobs() == null) return;

            for (final UUID owner : new ArrayList<>(Pet.getActivePets().keySet())) {
                final Player pl = Bukkit.getPlayer(owner);
                if (pl == null) continue;

                MCPets.getScheduler().runAtEntity(pl, task -> {
                    if (!testState(pl.getLocation())) return;

                    for (final Pet pet : Pet.getActivePetsForOwner(owner)) {
                        pet.despawn(PetDespawnReason.FLAG);
                    }

                    Language.CANT_FOLLOW_HERE.sendMessage(pl);
                });
            }
        }, 0L, 20L);
    }

    @Override
    public void stop() {
        if (task != null) task.cancel();
    }

}
