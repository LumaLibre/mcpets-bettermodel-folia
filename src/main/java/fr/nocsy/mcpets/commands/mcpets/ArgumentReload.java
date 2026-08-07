package fr.nocsy.mcpets.commands.mcpets;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.PPermission;
import fr.nocsy.mcpets.commands.AArgument;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.sql.PlayerData;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ArgumentReload extends AArgument {

    public ArgumentReload(CommandSender sender, String[] args) {
        super("reload", new int[]{1}, sender, args);
    }

    @Override
    public boolean additionalConditions() {
        return sender.hasPermission(PPermission.ADMIN.getPermission());
    }

    @Override
    public void commandEffect() {
        final Runnable reload = () -> {
            if (!fr.nocsy.mcpets.data.config.GlobalConfig.getInstance().isDatabaseSupport()) {
                PlayerData.saveDB();
            }
            MCPets.loadConfigs();
            final Runnable notify = () -> {
                Language.RELOAD_SUCCESS.sendMessage(sender);
                Language.HOW_MANY_PETS_LOADED.sendMessageFormatted(sender,
                        new FormatArg("%numberofpets%", Integer.toString(Pet.getObjectPets().size())));
            };
            if (sender instanceof Player player) {
                MCPets.getScheduler().runAtEntity(player, task -> notify.run());
            } else {
                notify.run();
            }
        };

        if (fr.nocsy.mcpets.data.config.GlobalConfig.getInstance().isDatabaseSupport()) {
            MCPets.getScheduler().runAsync(task -> {
                PlayerData.saveDB();
                MCPets.getScheduler().runNextTick(globalTask -> reload.run());
            });
        } else {
            MCPets.getScheduler().runNextTick(globalTask -> reload.run());
        }
    }
}
