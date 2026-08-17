package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.cosmetic.CosmeticManager;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CosmeticsCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public CosmeticsCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        if (args.length == 0) {
            sendList(player);
            return true;
        }

        if (args.length < 2) {
            Msg.send(player, "&cUsage: /cosmetics <trail|tag> <name>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "trail" -> selectTrail(player, args[1]);
            case "tag" -> selectTag(player, args[1]);
            case "theme" -> selectTheme(player, args[1]);
            case "pickaxeskin" -> selectPickaxeSkin(player, args[1]);
            case "customtag" -> setCustomTag(player, java.util.Arrays.copyOfRange(args, 1, args.length));
            default -> Msg.send(player, "&cUsage: /cosmetics <trail|tag|theme|pickaxeskin|customtag> <name>");
        }
        return true;
    }

    private void sendList(Player player) {
        CosmeticManager cm = plugin.getCosmeticManager();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        player.sendMessage(Msg.color("&d&l--- Cosmetic Trails ---"));
        player.sendMessage(Msg.color("&7none &8(free, active: " + ("none".equals(data.getActiveTrail()) ? "&ayes" : "&7no") + "&8)"));
        for (CosmeticManager.TrailOption option : cm.getTrails().values()) {
            boolean owned = cm.hasTrailAccess(player, data, option.id());
            boolean active = option.id().equals(data.getActiveTrail());
            String status = active ? "&aactive" : owned ? "&7owned" : "&d" + String.format("%,.0f", option.gemCost()) + " Gems";
            player.sendMessage(Msg.color("&7" + option.id() + " &8(" + status + "&8)"));
        }

        player.sendMessage(Msg.color("&d&l--- Chat Tags ---"));
        if (data.isCustomTagUnlocked() && !data.getCustomTagText().isEmpty()) {
            player.sendMessage(Msg.color("&e\u26a0 Your custom tag is active and overrides the list below: " + data.getCustomTagText()));
            player.sendMessage(Msg.color("&7Run &f/cosmetics customtag clear &7to use a list tag instead."));
        }
        player.sendMessage(Msg.color("&7none &8(free, active: " + ("none".equals(data.getActiveTag()) ? "&ayes" : "&7no") + "&8)"));
        for (CosmeticManager.TagOption option : cm.getTags().values()) {
            boolean owned = cm.hasTagAccess(player, data, option.id());
            boolean active = option.id().equals(data.getActiveTag());
            String status;
            if (active) {
                status = "&aactive";
            } else if (owned) {
                status = "&7owned";
            } else if (option.gemCost() <= 0 && option.requiredPlaytimeHours() > 0) {
                long remainingHours = Math.max(0, (long) (option.requiredPlaytimeHours() * 3600) - data.getTotalPlaytimeSeconds()) / 3600;
                status = "&e" + remainingHours + "h playtime left";
            } else {
                status = "&d" + String.format("%,.0f", option.gemCost()) + " Gems";
            }
            player.sendMessage(Msg.color("&7" + option.id() + " " + option.display() + "&r &8(" + status + "&8)"));
        }

        player.sendMessage(Msg.color("&d&l--- Box Themes ---"));
        player.sendMessage(Msg.color("&7classic &8(free, active: " + ("classic".equals(data.getActiveTheme()) ? "&ayes" : "&7no") + "&8)"));
        for (CosmeticManager.ThemeOption option : cm.getThemes().values()) {
            boolean owned = cm.hasThemeAccess(player, data, option.id());
            boolean active = option.id().equals(data.getActiveTheme());
            String status = active ? "&aactive" : owned ? "&7owned" : "&d" + String.format("%,.0f", option.gemCost()) + " Gems";
            player.sendMessage(Msg.color("&7" + option.id() + " &8(" + status + "&8)"));
        }

        player.sendMessage(Msg.color("&d&l--- Pickaxe Skins ---"));
        player.sendMessage(Msg.color("&7none &8(free, active: " + ("none".equals(data.getActivePickaxeSkin()) ? "&ayes" : "&7no") + "&8)"));
        for (CosmeticManager.PickaxeSkinOption option : cm.getPickaxeSkins().values()) {
            boolean owned = cm.hasPickaxeSkinAccess(player, data, option.id());
            boolean active = option.id().equals(data.getActivePickaxeSkin());
            String status = active ? "&aactive" : owned ? "&7owned" : "&d" + String.format("%,.0f", option.gemCost()) + " Gems";
            player.sendMessage(Msg.color("&7" + option.id() + " &8(" + status + "&8)"));
        }

        player.sendMessage(Msg.color("&7Use &f/cosmetics <trail|tag|theme|pickaxeskin> <name> &7to select. Buys automatically with Gems if not yet owned."));
    }

    private void selectTrail(Player player, String id) {
        CosmeticManager cm = plugin.getCosmeticManager();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if ("none".equalsIgnoreCase(id)) {
            data.setActiveTrail("none");
            Msg.send(player, "&7Trail disabled.");
            return;
        }

        CosmeticManager.TrailOption option = cm.getTrails().get(id.toLowerCase());
        if (option == null) {
            Msg.send(player, "&cUnknown trail. Run /cosmetics to see options.");
            return;
        }

        if (!cm.hasTrailAccess(player, data, option.id())) {
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), option.gemCost())) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", option.gemCost()) + " Gems &cto unlock this trail.");
                return;
            }
            data.getUnlockedTrails().add(option.id());
            Msg.send(player, "&dUnlocked the " + option.id() + " trail!");
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);
        }

        data.setActiveTrail(option.id());
        Msg.send(player, "&aTrail set to " + option.id() + ".");
    }

    private void selectTag(Player player, String id) {
        CosmeticManager cm = plugin.getCosmeticManager();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if ("none".equalsIgnoreCase(id)) {
            data.setActiveTag("none");
            Msg.send(player, "&7Chat tag disabled.");
            return;
        }

        CosmeticManager.TagOption option = cm.getTags().get(id.toLowerCase());
        if (option == null) {
            Msg.send(player, "&cUnknown tag. Run /cosmetics to see options.");
            return;
        }

        if (!cm.hasTagAccess(player, data, option.id())) {
            // A 0-gem-cost option isn't purchasable at all - it's earned (playtime,
            // permission), and withdrawGems(uuid, 0) would otherwise succeed
            // trivially, incorrectly granting access. Tell the player what's
            // actually missing instead of "buying" it for free.
            if (option.gemCost() <= 0) {
                if (option.requiredPlaytimeHours() > 0) {
                    long remainingSeconds = (long) (option.requiredPlaytimeHours() * 3600) - data.getTotalPlaytimeSeconds();
                    long remainingHours = Math.max(0, remainingSeconds) / 3600;
                    Msg.send(player, "&cYou need " + remainingHours + " more hour(s) of playtime to unlock this tag.");
                } else {
                    Msg.send(player, "&cYou haven't unlocked this tag yet.");
                }
                return;
            }
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), option.gemCost())) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", option.gemCost()) + " Gems &cto unlock this tag.");
                return;
            }
            data.getUnlockedTags().add(option.id());
            Msg.send(player, "&dUnlocked the " + option.id() + " tag!");
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);
        }

        data.setActiveTag(option.id());
        Msg.send(player, "&aChat tag set to " + option.id() + ".");
    }

    /**
     * Free-text custom chat tag. All color/formatting codes are stripped
     * entirely before storage - the bracket and color wrapper are fixed and
     * applied by the plugin, never player-controlled, so there's no way to
     * inject obfuscated/huge/spam formatting through this field regardless
     * of what a player types.
     */
    private void setCustomTag(Player player, String[] textArgs) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        double cost = plugin.getConfig().getDouble("custom-tag.gem-cost", 1500);

        if (textArgs.length >= 1 && "clear".equalsIgnoreCase(textArgs[0])) {
            data.setCustomTagText("");
            Msg.send(player, "&7Custom tag cleared. Falling back to your selected cosmetic tag (if any).");
            return;
        }

        if (textArgs.length == 0) {
            Msg.send(player, "&cUsage: /cosmetics customtag <text> &7(or &fclear&7). "
                    + (data.isCustomTagUnlocked() ? "&7Editing is free once unlocked."
                                                   : "&7Unlocking costs &d" + String.format("%,.0f", cost) + " Gems&7."));
            return;
        }

        int maxLength = plugin.getConfig().getInt("custom-tag.max-length", 16);
        String rawInput = String.join(" ", textArgs);
        String sanitized = rawInput.replaceAll("[&\u00a7]", "").trim();
        if (sanitized.length() > maxLength) sanitized = sanitized.substring(0, maxLength);

        if (sanitized.isEmpty()) {
            Msg.send(player, "&cThat text isn't valid - try letters and numbers only.");
            return;
        }

        if (!data.isCustomTagUnlocked()) {
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cto unlock a custom chat tag.");
                return;
            }
            data.setCustomTagUnlocked(true);
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.4f);
        }

        String wrapperColor = plugin.getConfig().getString("custom-tag.color", "&b");
        String finalTag = wrapperColor + "[" + sanitized + "] ";
        data.setCustomTagText(finalTag);
        Msg.send(player, "&aCustom chat tag set to: " + Msg.color(finalTag));
    }

    private void selectTheme(Player player, String id) {
        CosmeticManager cm = plugin.getCosmeticManager();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if ("classic".equalsIgnoreCase(id)) {
            data.setActiveTheme("classic");
            Msg.send(player, "&7Box theme set to classic (no border).");
            return;
        }

        CosmeticManager.ThemeOption option = cm.getThemes().get(id.toLowerCase());
        if (option == null) {
            Msg.send(player, "&cUnknown theme. Run /cosmetics to see options.");
            return;
        }

        if (!cm.hasThemeAccess(player, data, option.id())) {
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), option.gemCost())) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", option.gemCost()) + " Gems &cto unlock this theme.");
                return;
            }
            data.getUnlockedThemes().add(option.id());
            Msg.send(player, "&dUnlocked the " + option.id() + " box theme!");
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);
        }

        data.setActiveTheme(option.id());
        plugin.getBoxManager().applyThemeForOwner(player.getUniqueId(), option.border());
        Msg.send(player, "&aBox theme set to " + option.id() + "! Check your box.");
    }

    private void selectPickaxeSkin(Player player, String id) {
        CosmeticManager cm = plugin.getCosmeticManager();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if ("none".equalsIgnoreCase(id)) {
            data.setActivePickaxeSkin("none");
            plugin.getPickaxeManager().refresh(player);
            Msg.send(player, "&7Pickaxe skin reset to default (level-based appearance).");
            return;
        }

        CosmeticManager.PickaxeSkinOption option = cm.getPickaxeSkins().get(id.toLowerCase());
        if (option == null) {
            Msg.send(player, "&cUnknown pickaxe skin. Run /cosmetics to see options.");
            return;
        }

        if (!cm.hasPickaxeSkinAccess(player, data, option.id())) {
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), option.gemCost())) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", option.gemCost()) + " Gems &cto unlock this pickaxe skin.");
                return;
            }
            data.getUnlockedPickaxeSkins().add(option.id());
            Msg.send(player, "&dUnlocked the " + option.id() + " pickaxe skin!");
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);
        }

        data.setActivePickaxeSkin(option.id());
        plugin.getPickaxeManager().refresh(player);
        Msg.send(player, "&aPickaxe skin set to " + option.id() + "!");
    }
}
