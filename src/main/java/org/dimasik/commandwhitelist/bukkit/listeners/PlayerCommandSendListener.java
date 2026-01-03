package org.dimasik.commandwhitelist.bukkit.listeners;

import org.dimasik.commandwhitelist.bukkit.CommandWhitelistBukkit;
import org.dimasik.commandwhitelist.common.CWPermission;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.HashSet;

public class PlayerCommandSendListener implements Listener {
    @EventHandler(priority = EventPriority.NORMAL)
    public void PlayerCommandSendEvent(org.bukkit.event.player.PlayerCommandSendEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission(CWPermission.BYPASS.permission())) return;
        HashSet<String> commandList = CommandWhitelistBukkit.getCommands(player);
        event.getCommands().removeIf((cmd) -> !commandList.contains(cmd));
    }
}
