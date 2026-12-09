package com.exigentsol.ghastspeed;

import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bstats.charts.SingleLineChart;

/**
 * Anonymous usage statistics on bStats (https://bstats.org/plugin/bukkit/GhastSpeed/35948).
 * Besides bStats' own server data, three charts: how many harnesses were enchanted in anvils
 * since the last report, which enchantment is configured (its key, e.g. minecraft:soul_speed, or a
 * datapack's own), and whether anvil enchanting is on. bStats asks for the data every 30 minutes
 * on the main thread and sends it from its own thread. Server owners turn it off in
 * plugins/bStats/config.yml.
 */
final class UsageStats {
    static final int PLUGIN_ID = 35948;
    /** Set by the unit tests, so a test JVM never sends anything. */
    static final String OFF_PROPERTY = "ghastspeed.noUsageStats";

    private UsageStats() {}

    /** Starts bStats, or returns null when it is turned off for this JVM. */
    static Metrics start(GhastSpeed plugin) {
        if (Boolean.getBoolean(OFF_PROPERTY)) {
            return null;
        }
        Metrics metrics = new Metrics(plugin, PLUGIN_ID);
        metrics.addCustomChart(new SingleLineChart("harnesses_enchanted", () -> plugin.anvil().takeEnchantedCount()));
        metrics.addCustomChart(new SimplePie("enchantment", () -> plugin.settings().enchantment().getKey().asString()));
        metrics.addCustomChart(new SimplePie("anvil_enchanting", () -> plugin.settings().anvilEnchanting() ? "On" : "Off"));
        return metrics;
    }
}
