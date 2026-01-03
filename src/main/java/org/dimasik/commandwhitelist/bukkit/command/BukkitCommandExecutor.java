package org.dimasik.commandwhitelist.bukkit.command;

import org.bukkit.Bukkit;
import org.dimasik.commandwhitelist.bukkit.CommandWhitelistBukkit;
import org.dimasik.commandwhitelist.common.CWPermission;
import org.dimasik.commandwhitelist.common.CommandUtil;
import org.dimasik.commandwhitelist.common.commands.CWCommand;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.io.File;
import java.util.List;

public class BukkitCommandExecutor implements TabExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(CWCommand.helpComponent(label, sender.hasPermission(CWPermission.RELOAD.permission()), sender.hasPermission(CWPermission.ADMIN.permission())));
            return true;
        }
        try {
            CWCommand.CommandType commandType = CWCommand.CommandType.valueOf(args[0].toUpperCase());
            switch (commandType) {
                case RELOAD:
                    if (!sender.hasPermission(CWPermission.RELOAD.permission())) {
                        sender.sendMessage(CWCommand.miniMessage.deserialize(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().no_permission));
                        return true;
                    }
                    CommandWhitelistBukkit.getPlugin().reloadPluginConfig(sender);
                    return true;
                case ADD:
                    if (!sender.hasPermission(CWPermission.ADMIN.permission())) {
                        sender.sendMessage(CWCommand.miniMessage.deserialize(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().no_permission));
                        return true;
                    }
                    if (args.length == 3) {
                        CommandWhitelistBukkit.getPlugin().getRedisManager().publishMessage("add " + sender.getName() + " " + args[1] + " " + args[2]);
                    } else
                        sender.sendMessage(Component.text("/" + label + " add <group> <command>"));
                    return true;
                case REMOVE:
                    if (!sender.hasPermission(CWPermission.ADMIN.permission())) {
                        sender.sendMessage(CWCommand.miniMessage.deserialize(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().no_permission));
                        return true;
                    }
                    if (args.length == 3) {
                        CommandWhitelistBukkit.getPlugin().getRedisManager().publishMessage("add " + sender.getName() + " " + args[1] + " " + args[2]);
                    } else
                        sender.sendMessage(Component.text("/" + label + " remove <group> <command>"));
                    return true;
                case DUMP:
                    if (!sender.hasPermission(CWPermission.ADMIN.permission())) {
                        sender.sendMessage(CWCommand.miniMessage.deserialize(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().no_permission));
                        return true;
                    }
                    sender.sendMessage(Component.text("Dumping all available commands to a file..."));
                    if (CommandUtil.dumpAllBukkitCommands(CommandWhitelistBukkit.getServerCommands(), new File("plugins/CommandWhitelist/command_dump.yml"))) {
                        sender.sendMessage(Component.text("Commands dumped to command_dump.yml"));
                    } else {
                        sender.sendMessage(Component.text("Failed to save the file."));
                    }
                    return true;
                case HELP:
                default:
                    sender.sendMessage(CWCommand.helpComponent(label, sender.hasPermission(CWPermission.RELOAD.permission()), sender.hasPermission(CWPermission.ADMIN.permission())));
            }
        } catch (IllegalArgumentException e) {
            sender.sendMessage(CWCommand.helpComponent(label, sender.hasPermission(CWPermission.RELOAD.permission()), sender.hasPermission(CWPermission.ADMIN.permission())));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return CWCommand.commandSuggestions(
                CommandWhitelistBukkit.getConfigCache(),
                CommandWhitelistBukkit.getServerCommands(),
                args,
                sender.hasPermission(CWPermission.RELOAD.permission()),
                sender.hasPermission(CWPermission.ADMIN.permission()),
                CWCommand.ImplementationType.BUKKIT
        );
    }
}
