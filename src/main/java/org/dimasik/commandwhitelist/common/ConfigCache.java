package org.dimasik.commandwhitelist.common;

import org.dimasik.commandwhitelist.bukkit.CommandWhitelistBukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ConfigCache {

    private final File configFile;
    private FileConfiguration config;
    private final Object logger;
    private final boolean canDoProtocolLib;
    private final HashMap<String, CWGroup> groupList = new LinkedHashMap<>();
    public String prefix, command_denied, no_permission, no_such_subcommand, config_reloaded, added_to_whitelist,
            removed_from_whitelist, group_doesnt_exist, subcommand_denied;
    public boolean useProtocolLib = false;
    public MessageType messageType = MessageType.CHAT;
    public boolean debug = false;

    public ConfigCache(File configFile, boolean canDoProtocolLib, Object logger) {
        this.configFile = configFile;
        this.canDoProtocolLib = canDoProtocolLib;
        this.logger = logger;

        try {
            reloadConfig();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean reloadConfig() {

        createFiles();
        try {
            CommandWhitelistBukkit.getPlugin().reloadConfig();
            config = CommandWhitelistBukkit.getPlugin().getConfig();
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

        prefix = config.getString("messages.prefix");
        command_denied = config.getString("messages.command_denied");
        subcommand_denied = config.getString("messages.subcommand_denied");
        no_permission = config.getString("messages.no_permission");
        no_such_subcommand = config.getString("messages.no_such_subcommand");
        config_reloaded = config.getString("messages.config_reloaded");
        added_to_whitelist = config.getString("messages.added_to_whitelist");
        removed_from_whitelist = config.getString("messages.removed_from_whitelist");
        group_doesnt_exist = config.getString("messages.group_doesnt_exist");
        useProtocolLib = config.getBoolean("use_protocollib");
        debug = config.getBoolean("debug", false);
        try {
            String chatTypeId = config.getString("message_type");
            if (chatTypeId == null) {
                warn("Invalid message type. Using CHAT.");
            } else {
                messageType = MessageType.valueOf(chatTypeId.toUpperCase(Locale.ENGLISH));
            }
        } catch (IllegalArgumentException e) {
            warn("Invalid message type. Using CHAT.");
        }

        ConfigurationSection groupSection = config.getConfigurationSection("groups");
        for (String key : groupSection.getKeys(false)) {
            groupList.put(key, loadCWGroup(key, groupSection));
        }

        return saveConfig();
    }

    private boolean saveConfig() {
        try {
            CommandWhitelistBukkit.getPlugin().saveConfig();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void createFiles() {
        try {
            File parent = new File(configFile.getParent());
            if (!parent.exists())
                parent.mkdir();
            if (!configFile.exists())
                configFile.createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public CWGroup loadCWGroup(String id, ConfigurationSection section) {
        HashSet<String> commands = new HashSet<>();
        for (String cmd : section.getStringList(id + ".commands")) {
            if (cmd.contains(" ")) {
                String[] cmdSplit = cmd.split(" ");
                warn("CommandWhitelist - \"" + cmd + "\" is not a command. Loading it as \"" + cmdSplit[0] + "\".");
                cmd = cmdSplit[0];
            }
            if (commands.contains(cmd)) continue;
            commands.add(cmd);
        }
        List<String> subCommands = new ArrayList<>();
        for (String subCmd : section.getStringList(id + ".subcommands")) {
            if (!subCmd.contains(" ")) {
                warn("CommandWhitelist - \"" + subCmd + "\" is not a subcommand. Skipping it.");
                continue;
            }
            subCommands.add(subCmd);
        }
        String customCommandDeniedMessage = section.getString(id + ".custom_command_denied_message");
        return new CWGroup(id, commands, subCommands, customCommandDeniedMessage);
    }

    public void saveCWGroup(String id, CWGroup group) {
        config.set("groups." + id, group.serialize());
        saveConfig();
    }

    public HashMap<String, CWGroup> getGroupList() {
        return groupList;
    }

    private void warn(String log) {
        if (logger == null) {
            System.out.println("WARNING: "+log);
            return;
        }
        if (logger instanceof org.slf4j.Logger) {
            ((org.slf4j.Logger) logger).warn(log);
            return;
        }
        if (logger instanceof java.util.logging.Logger) {
            ((java.util.logging.Logger) logger).warning(log);
            return;
        }
    }

    public void debug(String log) {
        if (!debug) return;
        if (logger == null) {
            System.out.println("DEBUG: "+log);
            return;
        }
        if (logger instanceof org.slf4j.Logger) {
            ((org.slf4j.Logger) logger).info(log);
            return;
        }
        if (logger instanceof java.util.logging.Logger) {
            ((java.util.logging.Logger) logger).info(log);
            return;
        }
    }

}
