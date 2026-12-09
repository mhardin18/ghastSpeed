package com.exigentsol.ghastspeed;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;

/**
 * The settings from config.yml, checked. A value that can't be used is replaced by its default
 * and explained in {@link #warnings()}; each warning starts with the setting's name.
 */
record Settings(Enchantment enchantment, List<Double> boostPercent, boolean anvilEnchanting, boolean updateCheck,
                String updateCheckUrl, boolean debug, List<String> warnings) {

    static final String DEFAULT_ENCHANTMENT = "minecraft:soul_speed";
    static final List<Double> DEFAULT_BOOST = List.of(25.0, 50.0, 75.0);
    /** The largest boost one level may give (in percent): 100 times as fast is already unflyable. */
    static final double MAX_PERCENT = 10_000;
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
        boolean updateCheck = config.getBoolean("update-check", true);
        String updateCheckUrl = config.getString(UPDATE_CHECK_URL, UpdateChecker.DEFAULT_URL);
        boolean debug = config.getBoolean("debug", false);
        return new Settings(enchantment, List.copyOf(boost), anvil, updateCheck, updateCheckUrl, debug, List.copyOf(warnings));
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
