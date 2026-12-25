package io.github.lino9999.customenchants.feature;

import io.github.lino9999.customenchants.CustomEnchants;
import io.github.lino9999.customenchants.enchant.ItemData;
import io.github.lino9999.customenchants.enchant.MaterialRules;
import io.github.lino9999.customenchants.util.Inventories;
import io.github.lino9999.customenchants.util.Numbers;
import io.github.lino9999.customenchants.util.Text;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

public final class SpecialItems {
    public static final Map<String, Material> TYPES;

    static {
        Map<String, Material> types = new LinkedHashMap<>();
        types.put("aegis_scroll", Material.PAPER);
        types.put("eternal_scroll", Material.PAPER);
        types.put("unbinding_scroll", Material.INK_SAC);
        types.put("arcane_dust", Material.SUGAR);
        types.put("sealed_dust", Material.GUNPOWDER);
        types.put("inert_ash", Material.GLOWSTONE_DUST);
        types.put("rate_crystal", Material.PAPER);
        types.put("name_tag_scroll", Material.NAME_TAG);
        types.put("slot_expander", Material.NETHER_STAR);
        types.put("armor_core", Material.MAGMA_CREAM);
        types.put("weapon_core", Material.MAGMA_CREAM);
        types.put("tool_core", Material.MAGMA_CREAM);
        types.put("mining_counter", Material.COMPASS);
        types.put("angling_counter", Material.COMPASS);
        types.put("bounty_counter", Material.COMPASS);
        types.put("slayer_counter", Material.COMPASS);
        types.put("soul_harvester", Material.ENDER_EYE);
        types.put("soul_crystal", Material.AMETHYST_SHARD);
        types.put("lore_sorter", Material.PAPER);
        types.put("mystery_tome", Material.BOOK);
        TYPES = Collections.unmodifiableMap(types);
    }

    private final CustomEnchants plugin;

    public SpecialItems(CustomEnchants plugin) {
        this.plugin = plugin;
    }

    public ItemStack create(String type, int value, String group) {
        Material material = TYPES.get(type);
        if (material == null) throw new IllegalArgumentException("Unknown special item: " + type);
        if (!group.isEmpty() && !plugin.settings().groups().containsKey(group))
            throw new IllegalArgumentException("Unknown rarity: " + group);
        ItemStack item = new ItemStack(material);
        plugin.items().text(item, "kind", type);
        plugin.items().number(item, "value", Math.clamp(value, 1, 1000000));
        plugin.items().text(item, "group", group);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Text.color("&d" + title(type)));
        meta.setLore(
                List.of(
                        Text.color("&fVerdi: " + value),
                        Text.color("&fSjeldenhet: "
                                        + (group.isEmpty()
                                                ? "alle"
                                                : plugin.settings().groups().get(group).name())),
                        Text.color(
                                type.equals("sealed_dust")
                                                || type.equals("inert_ash")
                                                || type.equals("mystery_tome")
                                        ? "&eHøyreklikk for å åpne."
                                        : "&eDra den over en gjenstand for å bruke den.")));
        item.setItemMeta(meta);
        return item;
    }

    public boolean open(Player player, ItemStack item) {
        String kind = plugin.items().text(item, "kind");
        ItemStack reward;
        switch (kind) {
            case "mystery_tome" -> reward = plugin.enchants().randomBook(group(item));
            case "sealed_dust" ->
                    reward =
                            create(
                                    Numbers.roll(25) ? "arcane_dust" : "inert_ash",
                                    Numbers.random(1, 15),
                                    plugin.items().text(item, "group"));
            case "inert_ash" -> {
                item.setAmount(item.getAmount() - 1);
                if (item.getAmount() <= 0) player.getInventory().setItemInMainHand(null);
                player.updateInventory();
                plugin.message(player, "dust-empty");
                return true;
            }
            default -> {
                return false;
            }
        }
        if (!Inventories.fits(player, List.of(reward)))
            throw new IllegalArgumentException("Du har ikke plass i ryggsekken.");
        item.setAmount(item.getAmount() - 1);
        if (item.getAmount() <= 0) player.getInventory().setItemInMainHand(null);
        player.getInventory().addItem(reward);
        player.updateInventory();
        return true;
    }

    public ItemStack apply(Player player, ItemStack cursor, ItemStack original) {
        String kind = plugin.items().text(cursor, "kind");
        if (kind.isEmpty()) return null;
        if (ItemData.empty(original) || original.getAmount() != 1)
            throw new IllegalArgumentException("Velg ett utstyr eller én bok.");
        ItemStack target = original.clone();
        ItemData data = plugin.items();
        int value = data.number(cursor, "value");
        if (kind.equals("book")) {
            if (!player.hasPermission("customenchants.apply"))
                throw new IllegalArgumentException("Du har ikke tilgang til å bruke fortryllelsesbøker.");
            String id = data.text(cursor, "book_enchant");
            int level = data.number(cursor, "book_level");
            String problem =
                    plugin.enchants().check(target, plugin.enchants().definition(id), level);
            if (problem != null) throw new IllegalArgumentException(problem);
            if (Numbers.roll(data.number(cursor, "success"))) {
                if (!plugin.enchants().apply(player, target, id, level))
                    throw new IllegalArgumentException("Fortryllelsen ble avbrutt.");
                plugin.message(player, "book-success");
            } else {
                if (data.number(target, "aegis_scroll") > 0) data.number(target, "aegis_scroll", 0);
                else if (plugin.settings().destroyOnFailure()
                        && Numbers.roll(data.number(cursor, "destroy")))
                    target = new ItemStack(Material.AIR);
                if (!ItemData.empty(target)) data.render(target);
                plugin.message(player, "book-failed");
            }
            return target;
        }
        if (!player.hasPermission("customenchants.items"))
            throw new IllegalArgumentException("Du har ikke tilgang til å bruke slike gjenstander.");
        if (kind.equals("arcane_dust") || kind.equals("rate_crystal")) {
            if (!data.text(target, "kind").equals("book"))
                throw new IllegalArgumentException("Denne må brukes på en fortryllelsesbok.");
            var enchantment = plugin.enchants().definition(data.text(target, "book_enchant"));
            String group = data.text(cursor, "group");
            if (!group.isEmpty() && !group.equals(enchantment.group()))
                throw new IllegalArgumentException("Sjeldenheten må være den samme.");
            if (kind.equals("arcane_dust")) {
                if (data.number(target, "success") >= 100)
                    throw new IllegalArgumentException("Boka har allerede 100 % sjanse.");
                data.number(
                        target, "success", Math.min(100, data.number(target, "success") + value));
                data.number(target, "destroy", Math.max(0, data.number(target, "destroy") - value));
            } else {
                data.number(target, "success", Numbers.random(1, 100));
                data.number(target, "destroy", Numbers.random(0, 100));
            }
            plugin.enchants().refreshBook(target);
            return target;
        }
        if (!MaterialRules.equipment(target.getType()))
            throw new IllegalArgumentException("Denne må brukes på utstyr.");
        switch (kind) {
            case "aegis_scroll", "eternal_scroll" -> {
                if (data.number(target, kind) > 0)
                    throw new IllegalArgumentException("Gjenstanden er allerede beskyttet.");
                data.number(target, kind, 1);
            }
            case "slot_expander", "armor_core", "weapon_core", "tool_core" -> {
                String name = target.getType().name();
                if (kind.equals("armor_core") && !MaterialRules.armor(name))
                    throw new IllegalArgumentException("Velg en rustningsdel.");
                if (kind.equals("weapon_core")
                        && !(name.endsWith("_SWORD")
                                || name.endsWith("_AXE")
                                || name.endsWith("BOW")
                                || name.equals("TRIDENT")
                                || name.equals("MACE")
                                || name.endsWith("_SPEAR")))
                    throw new IllegalArgumentException("Velg et våpen.");
                if (kind.equals("tool_core")
                        && !(name.endsWith("_PICKAXE")
                                || name.endsWith("_SHOVEL")
                                || name.endsWith("_HOE")
                                || name.equals("FISHING_ROD")))
                    throw new IllegalArgumentException("Velg et verktøy.");
                int remaining = plugin.settings().maxSlots() - data.slots(target);
                if (remaining <= 0)
                    throw new IllegalArgumentException(
                            "Gjenstanden har allerede så mange plasser som mulig.");
                data.increment(target, "extra_slots", Math.min(value, remaining));
            }
            case "soul_crystal" -> data.increment(target, "souls", value);
            case "soul_harvester" -> {
                if (data.number(target, "tracker_souls") > 0)
                    throw new IllegalArgumentException("Gjenstanden har allerede en sjelehøster.");
                data.number(target, "tracker_souls", 1);
            }
            case "mining_counter", "angling_counter", "bounty_counter", "slayer_counter" -> {
                String tracker = kind.substring(0, kind.length() - 8);
                if (data.number(target, "tracker_" + tracker) > 0)
                    throw new IllegalArgumentException("Gjenstanden har allerede den telleren.");
                data.number(target, "tracker_" + tracker, 1);
            }
            case "unbinding_scroll" -> {
                List<String> removable =
                        data.enchants(target).keySet().stream()
                                .filter(
                                        id ->
                                                plugin.settings().enchants().containsKey(id)
                                                        && plugin.enchants()
                                                                .definition(id)
                                                                .removable())
                                .toList();
                if (removable.isEmpty())
                    throw new IllegalArgumentException("Gjenstanden har ingen fortryllelser som kan tas ut.");
                String id = removable.get(Numbers.random(0, removable.size() - 1));
                ItemStack book =
                        plugin.enchants()
                                .book(id, data.enchants(target).get(id), Math.min(100, value), 0);
                if (!Inventories.fits(player, List.of(book)))
                    throw new IllegalArgumentException("Du har ikke plass i ryggsekken.");
                plugin.enchants().remove(target, id);
                player.getInventory().addItem(book);
            }
            case "lore_sorter" -> data.render(target);
            case "name_tag_scroll" ->
                    throw new IllegalArgumentException(
                            "Hold utstyret og skriv /ce navn <navn> med en navnerull"
                                    + " i ryggsekken.");
            default -> throw new IllegalArgumentException("Høyreklikk for å bruke denne.");
        }
        data.render(target);
        return target;
    }

    public void rename(Player player, String name) {
        if (name.isBlank() || name.length() > 64)
            throw new IllegalArgumentException("Navnet må ha 1 til 64 tegn.");
        ItemStack item = player.getInventory().getItemInMainHand();
        if (ItemData.empty(item) || !MaterialRules.equipment(item.getType()))
            throw new IllegalArgumentException("Hold utstyret i hånden.");
        int tag = -1;
        for (int i = 0; i < 36; i++)
            if (plugin.items()
                    .text(player.getInventory().getItem(i), "kind")
                    .equals("name_tag_scroll")) {
                tag = i;
                break;
            }
        if (tag < 0)
            throw new IllegalArgumentException("Du trenger en navnerull i ryggsekken.");
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Text.color(name));
        item.setItemMeta(meta);
        ItemStack token = player.getInventory().getItem(tag);
        if (token != null) {
            if (token.getAmount() <= 1) player.getInventory().setItem(tag, null);
            else {
                token.setAmount(token.getAmount() - 1);
                player.getInventory().setItem(tag, token);
            }
        }
        player.updateInventory();
    }

    private String group(ItemStack item) {
        String group = plugin.items().text(item, "group");
        return group.isEmpty() ? "COMMON" : group;
    }

    private static final Map<String, String> NAMES =
            Map.ofEntries(
                    Map.entry("aegis_scroll", "Vernerull"),
                    Map.entry("eternal_scroll", "Evighetsrull"),
                    Map.entry("unbinding_scroll", "Løsningsrull"),
                    Map.entry("arcane_dust", "Magisk støv"),
                    Map.entry("sealed_dust", "Forseglet støv"),
                    Map.entry("inert_ash", "Død aske"),
                    Map.entry("rate_crystal", "Sjansekrystall"),
                    Map.entry("name_tag_scroll", "Navnerull"),
                    Map.entry("slot_expander", "Plassutvider"),
                    Map.entry("armor_core", "Rustningskjerne"),
                    Map.entry("weapon_core", "Våpenkjerne"),
                    Map.entry("tool_core", "Verktøykjerne"),
                    Map.entry("mining_counter", "Gruveteller"),
                    Map.entry("angling_counter", "Fisketeller"),
                    Map.entry("bounty_counter", "Spillerteller"),
                    Map.entry("slayer_counter", "Monsterteller"),
                    Map.entry("soul_harvester", "Sjelehøster"),
                    Map.entry("soul_crystal", "Sjelekrystall"),
                    Map.entry("lore_sorter", "Tekstrydder"),
                    Map.entry("mystery_tome", "Mystisk bok"));

    public static String title(String input) {
        String name = NAMES.get(input);
        if (name != null) return name;
        StringJoiner result = new StringJoiner(" ");
        for (String word : input.split("_"))
            result.add(word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1));
        return result.toString();
    }
}
