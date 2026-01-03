package org.dimasik.commandwhitelist.bukkit.manager;

import net.kyori.adventure.text.serializer.legacy.LegacyFormat;
import org.dimasik.commandwhitelist.bukkit.CommandWhitelistBukkit;
import org.dimasik.commandwhitelist.bukkit.configuration.ConfigManager;
import org.dimasik.commandwhitelist.bukkit.configuration.Pair;
import org.dimasik.commandwhitelist.bukkit.configuration.utility.PlaceholderUtils;
import org.dimasik.commandwhitelist.bukkit.utility.Parser;
import org.dimasik.commandwhitelist.common.commands.CWCommand;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;

public class RedisManager {
    private JedisPool jedisPool;
    private JedisPubSub pubSub;
    private final String host;
    private final int port;
    private final String user;
    private final String password;
    private final String channel;

    public RedisManager(String host, int port, String user, String password, String channel) {
        this.host = host;
        this.port = port;
        this.user = user;
        this.password = password;
        this.channel = channel;
        connect();
        subscribeToChannel();
    }

    public void connect() {
        try {
            JedisPoolConfig poolConfig = new JedisPoolConfig();
            poolConfig.setMaxTotal(10);
            poolConfig.setMaxIdle(5);
            poolConfig.setMinIdle(1);
            poolConfig.setTestOnBorrow(true);
            poolConfig.setTestOnReturn(true);
            poolConfig.setTestWhileIdle(true);

            if(user.isEmpty()) {
                jedisPool = new JedisPool(poolConfig,
                        host,
                        port,
                        2000,
                        password);
            }
            else {
                jedisPool = new JedisPool(poolConfig,
                        host,
                        port,
                        2000,
                        user,
                        password);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void subscribeToChannel() {
        pubSub = new JedisPubSub() {
            @Override
            public void onMessage(String channel, String message) {
                try{
                    String action = message.split(" ")[0];
                    switch (action.toLowerCase()){
                        case "add" -> {
                            String[] split = message.split(" ", 4);
                            String sender = split[1];
                            String group = split[2];
                            String cmd = split[3];
                            if(CWCommand.addToWhitelist(CommandWhitelistBukkit.getConfigCache(), cmd, group))
                                publishMessage("msg " + sender + " " + getServerString() + String.format(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().added_to_whitelist, cmd, group));
                            else
                                publishMessage("msg " + sender + " " + getServerString() + String.format(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().group_doesnt_exist, group));
                        }
                        case "remove" -> {
                            String[] split = message.split(" ", 4);
                            String sender = split[1];
                            String group = split[2];
                            String cmd = split[3];
                            CWCommand.removeFromWhitelist(CommandWhitelistBukkit.getConfigCache(), cmd, group);
                            if(CWCommand.addToWhitelist(CommandWhitelistBukkit.getConfigCache(), cmd, group)){
                                if(CWCommand.addToWhitelist(CommandWhitelistBukkit.getConfigCache(), cmd, group))
                                    publishMessage("msg " + sender + " " + getServerString() + String.format(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().removed_from_whitelist, cmd, group));
                                else
                                    publishMessage("msg " + sender + " " + getServerString() + String.format(CommandWhitelistBukkit.getConfigCache().prefix + CommandWhitelistBukkit.getConfigCache().group_doesnt_exist, group));
                            }
                        }
                        case "msg" -> {
                            String[] split = message.split(" ", 3);
                            String receiver = split[1];
                            String text = split[2];
                            Player p = Bukkit.getPlayer(receiver);
                            if(p != null){
                                p.sendMessage(CWCommand.miniMessage.deserialize(text));
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }
        };

        new Thread(() -> {
            try (Jedis jedis = jedisPool.getResource()) {
                jedis.subscribe(pubSub, channel);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).start();
    }
    
    private String getServerString(){
        return PlaceholderUtils.replace(
                ConfigManager.getString("redis.yml", "server.prefix", "<#E7E7E7>[<white>%server%<#E7E7E7>] <white>"),
                false,
                new Pair<>("%server%", ConfigManager.getString("redis.yml", "server.mode", "anarchy-1"))
        );
    }

    public void publishMessage(String message) {
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.publish(this.channel, message);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void close() {
        if (pubSub != null && pubSub.isSubscribed()) {
            pubSub.unsubscribe();
        }
        if (jedisPool != null) {
            jedisPool.close();
        }
    }
}
