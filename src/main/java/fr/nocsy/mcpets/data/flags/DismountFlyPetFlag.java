package fr.nocsy.mcpets.data.flags;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.Language;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class DismountFlyPetFlag extends AbstractFlag implements StoppableFlag {

    private WrappedTask task;

    public static String NAME = "mcpets-dismount-flying";

    public DismountFlyPetFlag(final MCPets instance) {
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
        else {
            MCPets.getLog().info("Starting flag " + getFlagName() + ".");
        }

        task = MCPets.getScheduler().runTimer(() -> {
            if (MCPets.getMythicMobs() == null)
                return;

            for (final UUID owner : Pet.getActivePets().keySet()) {
                for (final Pet pet : Pet.getActivePetsForOwner(owner)) {

                    final Player p = Bukkit.getPlayer(owner);
                    if (p != null) MCPets.getScheduler().runAtEntity(p, currentTask -> {
                        if (!pet.isMountable()) return;
                        if (!MCPets.getModeler().isFlyingMount(pet, owner)) return;
                        if (!pet.hasMount(p))
                            return;

                        final boolean hasToBeEjected = testState(p.getLocation());

                        if (hasToBeEjected) {
                            pet.dismount(p);
                            Language.NOT_MOUNTABLE_HERE.sendMessage(p);
                        }
                    });
                }
            }
        }, 0L, 20L);
    }

    @Override
    public void stop() {
        if (task != null) task.cancel();
    }
}
