package com.exigentsol.ghastspeed;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The settings from config.yml, checked. A value that can't be used is replaced by its default
 * and explained in {@link #warnings()}; each warning starts with the setting's name.
 */
record Settings(Enchantment enchantment, List<Double> boostPercent, boolean anvilEnchanting,
                Map<Material, Double> armorPoints, int armorCost, boolean updateCheck, String updateCheckUrl,
                boolean debug, List<String> warnings) {

    static final String DEFAULT_ENCHANTMENT = "minecraft:soul_speed";
    static final List<Double> DEFAULT_BOOST = List.of(25.0, 50.0, 75.0);
    /** The largest boost one level may give (in percent): 100 times as fast is already unflyable. */
    static final double MAX_PERCENT = 10_000;
    /** The game counts no more armor than this. */
    static final double MAX_ARMOR = 30;
    static final int DEFAULT_ARMOR_COST = 5;
    /** From 40 levels on, the client shows "Too Expensive!" instead of the cost. */
    static final int MAX_ARMOR_COST = 39;
    private static final String HORSE_ARMOR = "_HORSE_ARMOR";
    /** Vanilla's armor points for each horse armor; any kind added later is looked up on the server. */
    private static final Map<Material, Double> VANILLA_ARMOR = Map.of(
            Material.LEATHER_HORSE_ARMOR, 3.0, Material.COPPER_HORSE_ARMOR, 4.0, Material.IRON_HORSE_ARMOR, 5.0,
            Material.GOLDEN_HORSE_ARMOR, 7.0, Material.DIAMOND_HORSE_ARMOR, 11.0, Material.NETHERITE_HORSE_ARMOR, 19.0);
    /** Not in config.yml: where the update check asks for releases (the in-game tests point it at a fake server). */
    static final String UPDATE_CHECK_URL = "update-check-url";

    static Settings read(YamlConfiguration config) {
        List<String> warnings = new ArrayList<>();
        String name = config.getString("enchantment", DEFAULT_ENCHANTMENT);
        Enchantment enchantment = enchantment(name);
        if (enchantment == null) {
            warnings.add("enchantment: there's no enchantment '" + name + "'; using " + DEFAULT_ENCHANTMENT + ".");
            enchantment = enchantment(DEFAULT_ENCHANTMENT);
        }
        List<Double> boost = new ArrayList<>();
        List<?> raw = config.isList("speed-boost-percent") ? config.getList("speed-boost-percent")
                : config.contains("speed-boost-percent") ? List.of(config.get("speed-boost-percent")) : DEFAULT_BOOST;
        for (Object o : raw) {
            Double value = o instanceof Number n ? Double.valueOf(n.doubleValue()) : parse(String.valueOf(o));
            if (value == null || value < 0 || value > MAX_PERCENT || value.isNaN()) {
                warnings.add("speed-boost-percent: '" + o + "' isn't a number from 0 to " + (int) MAX_PERCENT
                        + "; using " + DEFAULT_BOOST + ".");
                boost = new ArrayList<>(DEFAULT_BOOST);
                break;
            }
            boost.add(value);
        }
        if (boost.isEmpty()) {
            warnings.add("speed-boost-percent: the list is empty; using " + DEFAULT_BOOST + ".");
            boost = new ArrayList<>(DEFAULT_BOOST);
        }
        boolean anvil = config.getBoolean("anvil-enchanting", true);
        Map<Material, Double> armor = armorPoints(config.get("armor-points", List.of()), warnings);
        Object rawCost = config.get("armor-cost", DEFAULT_ARMOR_COST);
        int armorCost = DEFAULT_ARMOR_COST;
        if (rawCost instanceof Integer cost && cost >= 1 && cost <= MAX_ARMOR_COST) {
            armorCost = cost;
        } else {
            warnings.add("armor-cost: '" + rawCost + "' isn't a whole number from 1 to " + MAX_ARMOR_COST + "; using "
                    + DEFAULT_ARMOR_COST + ".");
        }
        boolean updateCheck = config.getBoolean("update-check", true);
        String updateCheckUrl = config.getString(UPDATE_CHECK_URL, UpdateChecker.DEFAULT_URL);
        boolean debug = config.getBoolean("debug", false);
        return new Settings(enchantment, List.copyOf(boost), anvil, Map.copyOf(armor), armorCost, updateCheck,
                updateCheckUrl, debug, List.copyOf(warnings));
    }

    /**
     * The armor points each kind of horse armor puts on a harness: vanilla's own value, unless the
     * setting (entries like iron:5) gives another. With a bad entry, vanilla's values are used for all.
     */
    private static Map<Material, Double> armorPoints(Object raw, List<String> warnings) {
        Map<Material, Double> vanilla = new EnumMap<>(VANILLA_ARMOR);
        for (Material m : Material.values()) {
            if (!m.isLegacy() && m.name().endsWith(HORSE_ARMOR) && !vanilla.containsKey(m)) {
                vanilla.put(m, m.getDefaultAttributeModifiers(EquipmentSlot.BODY).get(Attribute.ARMOR).stream()
                        .mapToDouble(AttributeModifier::getAmount).sum());
            }
        }
        Map<Material, Double> out = new EnumMap<>(vanilla);
        for (Object entry : raw instanceof List<?> list ? list : List.of(raw)) {
            String[] parts = String.valueOf(entry).split(":", 2);
            Material type = horseArmor(parts[0], vanilla);
            Double points = parts.length == 2 ? parse(parts[1]) : null;
            if (type == null || points == null || !(points >= 0 && points <= MAX_ARMOR)) {
                warnings.add("armor-points: '" + entry + "' isn't a kind of horse armor and a number from 0 to "
                        + (int) MAX_ARMOR + ", like iron:5; using vanilla's values.");
                return vanilla;
            }
            out.put(type, points);
        }
        return out;
    }

    /** "iron" is iron horse armor, and "gold" golden horse armor; null if there's no such horse armor. */
    private static Material horseArmor(String name, Map<Material, Double> known) {
        String upper = name.trim().toUpperCase(Locale.ROOT);
        Material m = Material.getMaterial((upper.equals("GOLD") ? "GOLDEN" : upper) + HORSE_ARMOR);
        return m != null && known.containsKey(m) ? m : null;
    }

    /** The boost in percent for a level of the enchantment: 0 below level I, the last entry above the list. */
    double percentFor(int level) {
        return percentFor(boostPercent, level);
    }

    static double percentFor(List<Double> boostPercent, int level) {
        if (level <= 0 || boostPercent.isEmpty()) {
            return 0;
        }
        return boostPercent.get(Math.min(level, boostPercent.size()) - 1);
    }

    /** The enchantment with this key ("soul_speed" means minecraft:soul_speed), or null if there's none. */
    static Enchantment enchantment(String name) {
        if (name == null) {
            return null;
        }
        NamespacedKey key = NamespacedKey.fromString(name.trim().toLowerCase(Locale.ROOT));
        if (key == null) {
            return null;
        }
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(key);
    }

    private static Double parse(String s) {
        try {
            return Double.parseDouble(s.trim().replace("%", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
