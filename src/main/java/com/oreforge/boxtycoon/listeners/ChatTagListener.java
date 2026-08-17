package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

/**
 * Uses the legacy AsyncPlayerChatEvent for simplicity - it's deprecated in
 * favor of Paper's Adventure-based AsyncChatEvent (which supports full rich
 * text/hover components), but still works reliably for a plain prefix like
 * this. If OreForge later needs clickable/hoverable chat elements, swap this
 * listener for io.papermc.paper.event.player.AsyncChatEvent instead.
 */
public class ChatTagListener implements Listener {

    private final OreForgePlugin plugin;

    public ChatTagListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        com.oreforge.boxtycoon.data.PlayerData data = plugin.getDataManager().get(event.getPlayer().getUniqueId());
        StringBuilder prefix = new StringBuilder();

        if (event.getPlayer().getUniqueId().equals(plugin.getCrownManager().getCurrentHolder())) {
            prefix.append("&6\u265B ");
        }

        if (data.isSubscriptionActive()) {
            prefix.append(plugin.getConfig().getString("subscription.tag", "&b[OreForge+] "));
        }

        // A purchased custom tag always wins over a fixed-list cosmetic tag if one is set.
        if (data.isCustomTagUnlocked() && !data.getCustomTagText().isEmpty()) {
            prefix.append(data.getCustomTagText());
        } else {
            String tag = plugin.getCosmeticManager().getActiveTagDisplay(event.getPlayer());
            if (!tag.isEmpty()) prefix.append(tag);
        }

        if (prefix.length() == 0) return;
        event.setFormat(Msg.color(prefix.toString()) + event.getFormat());
    }
}
