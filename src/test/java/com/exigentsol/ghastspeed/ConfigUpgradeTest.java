package com.exigentsol.ghastspeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigUpgradeTest {

    private static String shipped() throws Exception {
        return Files.readString(Path.of("src/main/resources/config.yml")).replace("\r\n", "\n");
    }

    @Test
    void theShippedFileNeedsNothing() throws Exception {
        assertFalse(ConfigUpgrade.addMissing(shipped(), shipped()).changed());
    }

    @Test
    void missingSettingsAreAddedWithTheirExplanationAndValuesKept() throws Exception {
        String old = "enchantment: minecraft:swift_sneak # mine\nspeed-boost-percent: [5, 10]\n";
        ConfigUpgrade.Result result = ConfigUpgrade.addMissing(old, shipped());
        assertEquals(List.of("anvil-enchanting", "armor-points", "armor-durability", "armor-cost", "update-check", "debug"), result.added());
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(result.text());
        assertEquals("minecraft:swift_sneak", y.getString("enchantment"));
        assertEquals(List.of(5, 10), y.getIntegerList("speed-boost-percent"));
        assertTrue(y.getBoolean("anvil-enchanting"));
        assertTrue(result.text().contains("# mine"), "a note at the end of a line stays");
        assertTrue(result.text().contains("# Log every boost"), result.text());
        assertFalse(ConfigUpgrade.addMissing(result.text(), shipped()).changed(), "a second run changes nothing");
    }

    @Test
    void commandWritesOneLine() {
        String text = "# x\nenchantment: minecraft:soul_speed # keep\nspeed-boost-percent: [1, 2]\n";
        String after = ConfigCommand.withValue(text, "speed-boost-percent", "[10, 20, 30, 40]", List.of());
        assertEquals("# x\nenchantment: minecraft:soul_speed # keep\nspeed-boost-percent: [10, 20, 30, 40]\n", after);
        assertEquals("[10, 20.5]", ConfigCommand.yamlValue(List.of(25, 50, 75), "10, 20.5"));
        assertEquals("false", ConfigCommand.yamlValue(true, "off"));
    }
}
