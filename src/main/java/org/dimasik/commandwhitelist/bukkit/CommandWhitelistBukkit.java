package org.dimasik.commandwhitelist.bukkit;

import org.dimasik.commandwhitelist.bukkit.command.BukkitCommandExecutor;
import org.dimasik.commandwhitelist.bukkit.configuration.ConfigManager;
import org.dimasik.commandwhitelist.bukkit.listeners.AsyncTabCompleteBlockerListener;
import org.dimasik.commandwhitelist.bukkit.listeners.PlayerCommandPreProcessListener;
import org.dimasik.commandwhitelist.bukkit.listeners.PlayerCommandSendListener;
import org.dimasik.commandwhitelist.bukkit.listeners.TabCompleteBlockerListener;
import org.dimasik.commandwhitelist.bukkit.listeners.protocollib.PacketCommandPreProcessListener;
import org.dimasik.commandwhitelist.bukkit.manager.RedisManager;
import org.dimasik.commandwhitelist.common.CWGroup;
import org.dimasik.commandwhitelist.common.ConfigCache;
import org.dimasik.commandwhitelist.common.commands.CWCommand;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.help.HelpTopic;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Getter
public class CommandWhitelistBukkit extends JavaPlugin {

    private static CommandWhitelistBukkit commandWhitelist;
    @Getter
    private static ConfigCache configCache;
    private RedisManager redisManager;

    @Override
    public void onEnable() {

        commandWhitelist = this;

        reloadPluginConfig();

        Plugin protocollib = getServer().getPluginManager().getPlugin("ProtocolLib");

        if (!getConfigCache().useProtocolLib || protocollib == null || !protocollib.isEnabled()) {
            getServer().getPluginManager().registerEvents(new PlayerCommandPreProcessListener(), this);
        } else {
            PacketCommandPreProcessListener.protocol(this);
            getLogger().warning("Using ProtocolLib for command filter!");
            getLogger().warning("Please make sure you actually need this. This is not a \"better way to do it\".");
        }
        try {
            // Use paper's async tab completions if possible
            Class.forName("com.destroystokyo.paper.event.server.AsyncTabCompleteEvent");
            getServer().getPluginManager().registerEvents(new AsyncTabCompleteBlockerListener(), this);
        } catch (ClassNotFoundException ignored) {
        }
        getServer().getPluginManager().registerEvents(new TabCompleteBlockerListener(), this);
        getServer().getPluginManager().registerEvents(new PlayerCommandSendListener(), this);

        PluginCommand command = getCommand("commandwhitelist");
        if (command != null) {
            BukkitCommandExecutor executor = new BukkitCommandExecutor();
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        setupConfig();
        setupRedis();
    }

    @Override
    public void onDisable(){
        if(redisManager != null)
            redisManager.close();
    }

    private void setupConfig(){
        String[] files = {
                "redis.yml",
        };
        for(String filePath : files) {
            File file = new File(super.getDataFolder(), filePath);
            if (!file.exists()) {
                super.saveResource(filePath, false);
            }
        }
        ConfigManager.init(this);
    }

    private void setupRedis(){
        redisManager = new RedisManager(
                ConfigManager.getString("redis.yml", "redis.host", "localhost"),
                ConfigManager.getInt("redis.yml", "redis.port", 6379),
                ConfigManager.getString("redis.yml", "redis.user", "сайнес гпт кодер"),
                ConfigManager.getString("redis.yml", "redis.password", "password"),
                ConfigManager.getString("redis.yml", "redis.channel", "core")
        );
    }

    private void reloadPluginConfig() {
        File configFile = new File("plugins/CommandWhitelist/config.yml");
        if (configCache == null) {
            try {
                configCache = new ConfigCache(configFile, true, getSLF4JLogger());
            } catch (NoSuchMethodError e) {
                configCache = new ConfigCache(configFile, true, null);
            }
            return;
        }
        configCache.reloadConfig();
    }

    public void reloadPluginConfig(CommandSender sender) {
        CompletableFuture.runAsync(() -> {
            reloadPluginConfig();
            try {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.updateCommands();
                }
            } catch (Exception ignored) {}
            sender.sendMessage(CWCommand.miniMessage.deserialize(configCache.prefix + configCache.config_reloaded));
        });
    }

    public static CommandWhitelistBukkit getPlugin() {
        return commandWhitelist;
    }

    /**
     * @param player Bukkit Player
     * @return commands available to the player
     */
    public static HashSet<String> getCommands(Player player) {
        HashSet<String> commandList = new HashSet<>();
        HashMap<String, CWGroup> groups = configCache.getGroupList();
        for (Map.Entry<String, CWGroup> s : groups.entrySet()) {
            if (s.getKey().equalsIgnoreCase("default"))
                commandList.addAll(s.getValue().getCommands());
            else if (player.hasPermission(s.getValue().getPermission()))
                commandList.addAll(s.getValue().getCommands());
        }
        return commandList;
    }

    /**
     * @param player Bukkit Player
     * @return subcommands unavailable for the player
     */
    public static HashSet<String> getSuggestions(Player player) {
        HashSet<String> suggestionList = new HashSet<>();
        HashMap<String, CWGroup> groups = configCache.getGroupList();
        for (Map.Entry<String, CWGroup> s : groups.entrySet()) {
            if (s.getKey().equalsIgnoreCase("default"))
                suggestionList.addAll(s.getValue().getSubCommands());
            if (!player.hasPermission(s.getValue().getPermission())) continue;
            suggestionList.addAll(s.getValue().getSubCommands());
        }
        return suggestionList;
    }

    /**
     * @return Command denied message. Will use custom if command exists in any group.
     */
    public static String getCommandDeniedMessage(String command) {
        String commandDeniedMessage = configCache.command_denied;
        HashMap<String, CWGroup> groups = configCache.getGroupList();
        for (CWGroup group : groups.values()) {
            if (group.getCommands().contains(command)) {
                if (group.getCommandDeniedMessage() == null || group.getCommandDeniedMessage().isEmpty()) continue;
                commandDeniedMessage = group.getCommandDeniedMessage();
                break; // get first message we find
            }
        }
        return commandDeniedMessage;
    }

    public static ArrayList<String> getServerCommands() {
        try {
            return new ArrayList<>(Bukkit.getCommandMap().getKnownCommands().keySet());
        } catch (NoSuchMethodError error) {
            HashSet<String> commands = new HashSet<>();
            for (HelpTopic topic : Bukkit.getHelpMap().getHelpTopics()) {
                String cmd = topic.getName();
                if (Character.isUpperCase(cmd.charAt(0))) continue;
                commands.add(topic.getName());
            }
            return new ArrayList<>(commands);
        }
    }
}
