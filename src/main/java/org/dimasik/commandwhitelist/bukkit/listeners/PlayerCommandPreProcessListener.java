package org.dimasik.commandwhitelist.bukkit.listeners;

import org.dimasik.commandwhitelist.bukkit.CommandWhitelistBukkit;
import org.dimasik.commandwhitelist.common.CWPermission;
import org.dimasik.commandwhitelist.common.CommandUtil;
import org.dimasik.commandwhitelist.common.ConfigCache;
import org.dimasik.commandwhitelist.common.commands.CWCommand;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.HashSet;

public class PlayerCommandPreProcessListener implements Listener {
    @EventHandler(priority = EventPriority.LOWEST)
    public void PlayerExecuteCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission(CWPermission.BYPASS.permission())) return;
        String caseSensitiveLabel = CommandUtil.getCommandLabel(event.getMessage());
        String label = caseSensitiveLabel.toLowerCase();
        String messageWithoutSlash = event.getMessage().startsWith("/") ? event.getMessage().substring(1) : event.getMessage();

        ConfigCache config = CommandWhitelistBukkit.getConfigCache();

        HashSet<String> commands = CommandWhitelistBukkit.getCommands(player);
        if (!commands.contains(label)) {
            event.setCancelled(true);
            Component message = CWCommand.getParsedErrorMessage(
                    messageWithoutSlash,
                    config.prefix + CommandWhitelistBukkit.getCommandDeniedMessage(label)
            );
            switch (config.messageType) {
                case CHAT:
                    player.sendMessage(message);
                    break;
                case ACTIONBAR:
                    player.sendActionBar(message);
                    break;
            }
            return;
        }

        HashSet<String> bannedSubCommands = CommandWhitelistBukkit.getSuggestions(player);

        for (String bannedSubCommand : bannedSubCommands) {
            if (messageWithoutSlash.startsWith(bannedSubCommand)) {
                event.setCancelled(true);
                player.sendMessage(CWCommand.miniMessage.deserialize(config.prefix + config.subcommand_denied));
                return;
            }
        }

    }
}
