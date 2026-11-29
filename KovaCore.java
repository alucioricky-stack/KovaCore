package dev.kova.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

public final class KovaCore extends JavaPlugin implements Listener {
    private static final String SPAWNER_TITLE = ChatColor.DARK_AQUA + "KOVA Spawners";
    private static final String ADMIN_TITLE = ChatColor.DARK_RED + "KOVA Admin";
    private final Map<UUID, Boolean> flying = new HashMap<>();

    @Override public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        register("ec", this::enderChest);
        register("craft", this::craft);
        register("fly", this::fly);
        register("sign", this::sign);
        register("spawner", this::spawner);
        register("kova", this::kova);
        getLogger().info("KOVA Core enabled.");
    }

    private void register(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command != null) command.setExecutor(executor);
    }
    private String msg(String key) {
        return ChatColor.translateAlternateColorCodes('&',
            getConfig().getString("messages.prefix", "&8[&bKOVA&8] ") +
            getConfig().getString("messages." + key, "&cUnavailable."));
    }
    private boolean enabled(Player p, String feature) {
        if (!getConfig().getBoolean("features." + feature, true)) {
            p.sendMessage(msg("disabled")); return false;
        }
        return true;
    }
    private boolean allowed(Player p, String permission) {
        if (!p.hasPermission(permission)) { p.sendMessage(msg("no-permission")); return false; }
        return true;
    }
    private boolean enderChest(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) return true;
        if (!enabled(p,"ec") || !allowed(p,"kova.ec")) return true;
        p.openInventory(p.getEnderChest()); return true;
    }
    private boolean craft(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) return true;
        if (!enabled(p,"craft") || !allowed(p,"kova.craft")) return true;
        p.openWorkbench(null, true); return true;
    }
    private boolean fly(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
        if (!enabled(p,"fly") || !allowed(p,"kova.fly")) return true;
        boolean next = !p.getAllowFlight();
        p.setAllowFlight(next);
        if (!next) p.setFlying(false);
        p.sendMessage(ChatColor.AQUA + "Flight " + (next ? "enabled." : "disabled."));
        return true;
    }
    private boolean sign(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) return true;
        if (!enabled(p,"sign") || !allowed(p,"kova.sign")) return true;
        if (p.getTargetBlockExact(6) == null ||
            !(p.getTargetBlockExact(6).getState() instanceof org.bukkit.block.Sign signBlock)) {
            p.sendMessage(ChatColor.RED + "Look at a sign within 6 blocks."); return true;
        }
        p.openSign(signBlock);
        return true;
    }
    private boolean spawner(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
        if (!enabled(p,"spawner")) return true;
        if (a.length > 0) {
            if (!allowed(p,"kova.spawner.admin")) return true;
            if (a[0].equalsIgnoreCase("reload")) {
                reloadConfig(); p.sendMessage(ChatColor.GREEN + "KOVA config reloaded."); return true;
            }
            if (a[0].equalsIgnoreCase("panel")) { openSpawnerAdmin(p); return true; }
            if (a[0].equalsIgnoreCase("give")) {
                if (a.length < 2) { p.sendMessage("/spawner give <type> [amount]"); return true; }
                giveSpawner(p,a[1], a.length > 2 ? parseAmount(a[2]) : 1); return true;
            }
            if (a[0].equalsIgnoreCase("remove")) {
                if (a.length < 2) { p.sendMessage("/spawner remove <type>"); return true; }
                removeSpawner(p,a[1]); return true;
            }
            p.sendMessage(ChatColor.YELLOW + "Admin: /spawner panel | give <type> [amount] | remove <type> | reload");
            return true;
        }
        if (!allowed(p,"kova.spawner.use")) return true;
        openSpawnerMenu(p); return true;
    }
    private int parseAmount(String value) {
        try { return Math.max(1, Math.min(64, Integer.parseInt(value))); }
        catch (NumberFormatException ex) { return 1; }
    }
    private void openSpawnerMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, SPAWNER_TITLE);
        List<String> types = getConfig().getStringList("spawners.available-types");
        int slot = 0;
        for (String type : types) {
            if (slot >= 27) break;
            Material mat = Material.SPAWNER;
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + type.replace('_',' ') + " Spawner");
            meta.setLore(List.of(ChatColor.GRAY + "Spawner type", ChatColor.YELLOW + "KOVA virtual spawner system"));
            item.setItemMeta(meta); inv.setItem(slot++, item);
        }
        p.openInventory(inv);
    }
    private void openSpawnerAdmin(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, ADMIN_TITLE);
        inv.setItem(11, named(Material.SPAWNER, ChatColor.GREEN + "Give spawner",
            ChatColor.GRAY + "Use /spawner give <type> [amount]"));
        inv.setItem(13, named(Material.BARRIER, ChatColor.RED + "Remove spawner",
            ChatColor.GRAY + "Use /spawner remove <type>"));
        inv.setItem(15, named(Material.PAPER, ChatColor.YELLOW + "Reload settings",
            ChatColor.GRAY + "Use /spawner reload"));
        p.openInventory(inv);
    }
    private ItemStack named(Material material, String name, String lore) {
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name); meta.setLore(List.of(lore)); item.setItemMeta(meta); return item;
    }
    private void giveSpawner(Player p, String type, int amount) {
        String normalized = type.toUpperCase(Locale.ROOT);
        if (!getConfig().getStringList("spawners.available-types").contains(normalized)) {
            p.sendMessage(ChatColor.RED + "Unknown/disabled spawner type."); return;
        }
        ItemStack item = new ItemStack(Material.SPAWNER, amount);
        ItemMeta meta = item.getItemMeta(); meta.setDisplayName(ChatColor.GOLD + normalized + " Spawner");
        meta.setLore(List.of(ChatColor.DARK_GRAY + "KOVA_TYPE:" + normalized)); item.setItemMeta(meta);
        Map<Integer, ItemStack> leftover = p.getInventory().addItem(item);
        leftover.values().forEach(drop -> p.getWorld().dropItemNaturally(p.getLocation(), drop));
        p.sendMessage(ChatColor.GREEN + "Given " + amount + " " + normalized + " spawner(s).");
    }
    private void removeSpawner(Player p, String type) {
        String normalized = type.toUpperCase(Locale.ROOT);
        int removed = 0;
        for (int i=0; i<p.getInventory().getSize(); i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it == null || it.getType()!=Material.SPAWNER || !it.hasItemMeta()) continue;
            List<String> lore = it.getItemMeta().getLore();
            if (lore != null && lore.contains(ChatColor.DARK_GRAY + "KOVA_TYPE:" + normalized)) {
                removed += it.getAmount(); p.getInventory().setItem(i,null);
            }
        }
        p.sendMessage(ChatColor.GREEN + "Removed " + removed + " KOVA " + normalized + " spawner(s) from your inventory.");
    }
    private boolean kova(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) return true;
        if (!allowed(p,"kova.admin")) return true;
        if (!getConfig().getBoolean("features.admin-gui",true)) { p.sendMessage(msg("disabled")); return true; }
        Inventory inv = Bukkit.createInventory(null, 27, ADMIN_TITLE);
        String[] keys = {"ec","craft","fly","sign","spawner"};
        Material[] icons = {Material.ENDER_CHEST,Material.CRAFTING_TABLE,Material.FEATHER,Material.OAK_SIGN,Material.SPAWNER};
        for (int i=0;i<keys.length;i++) {
            boolean on = getConfig().getBoolean("features."+keys[i],true);
            inv.setItem(10+i, named(icons[i], (on?ChatColor.GREEN:ChatColor.RED)+keys[i].toUpperCase(Locale.ROOT),
                ChatColor.GRAY+"Click to "+(on?"disable":"enable")));
        }
        p.openInventory(inv); return true;
    }
    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = e.getView().getTitle();
        if (title.equals(ADMIN_TITLE)) {
            e.setCancelled(true);
            if (!p.hasPermission("kova.admin")) return;
            int slot=e.getRawSlot();
            String[] keys={"ec","craft","fly","sign","spawner"};
            if (slot>=10 && slot<15) {
                String key=keys[slot-10];
                getConfig().set("features."+key,!getConfig().getBoolean("features."+key,true));
                saveConfig(); p.sendMessage(ChatColor.GREEN+key+" is now "+(getConfig().getBoolean("features."+key)?"enabled":"disabled")+".");
                kova(p,null,"kova",new String[0]);
            }
        } else if (title.equals(SPAWNER_TITLE)) {
            e.setCancelled(true);
        }
    }
}
