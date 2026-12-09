package com.exigentsol.ghastspeed;

import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.World;
import org.bukkit.entity.HappyGhast;

/**
 * Anonymous usage statistics on bStats (https://bstats.org/plugin/bukkit/GhastSpeed/35948).
 * Besides bStats' own server data, three charts: how many loaded happy ghasts have a boost, which
 * enchantment is configured, and whether anvil enchanting is on. bStats asks for the data every
 * 30 minutes on the main thread and sends it from its own thread. Server owners turn it off in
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
        metrics.addCustomChart(new SimplePie("boosted_ghasts", () -> range(countBoosted(plugin))));
        metrics.addCustomChart(new SimplePie("enchantment", () -> plugin.settings().enchantment().getKey().asString()));
        metrics.addCustomChart(new SimplePie("anvil_enchanting", () -> plugin.settings().anvilEnchanting() ? "on" : "off"));
        return metrics;
    }

    /** Happy ghasts in loaded chunks that the plugin is speeding up. */
    static int countBoosted(GhastSpeed plugin) {
        int count = 0;
        for (World world : plugin.getServer().getWorlds()) {
            for (HappyGhast ghast : world.getEntitiesByClass(HappyGhast.class)) {
                if (plugin.boost().currentPercent(ghast) > 0) {
                    count++;
                }
            }
        }
        return count;
    }

    /** The count as a range, so no server is identifiable by its exact number. */
    static String range(int n) {
        if (n <= 0) return "0";
        if (n == 1) return "1";
        if (n <= 5) return "2-5";
        if (n <= 10) return "6-10";
        if (n <= 25) return "11-25";
        return "over 25";
    }
}
