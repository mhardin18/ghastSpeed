package com.exigentsol.ghastspeed;

import org.bukkit.plugin.java.JavaPlugin;

public class GhastSpeed extends JavaPlugin { // not final: MockBukkit subclasses it in unit tests

    @Override
    public void onEnable() {
        getLogger().info("GhastSpeed " + getPluginMeta().getVersion() + " enabled.");
    }
}
