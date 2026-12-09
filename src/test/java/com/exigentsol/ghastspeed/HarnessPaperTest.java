package com.exigentsol.ghastspeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HappyGhast;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.view.AnvilView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class HarnessPaperTest {

    private ServerMock server;
    private GhastSpeed plugin;
    private WorldMock world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(GhastSpeed.class);
        world = server.addSimpleWorld("world");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemStack harness(Enchantment e, int level) {
        ItemStack h = new ItemStack(Material.WHITE_HARNESS);
        if (level > 0) {
            h.addUnsafeEnchantment(e, level);
        }
        return h;
    }

    private static ItemStack book(Enchantment e, int level) {
        ItemStack b = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) b.getItemMeta();
        meta.addStoredEnchant(e, level, true);
        b.setItemMeta(meta);
        return b;
    }

    /** A happy ghast with a flying speed (MockBukkit's has none; a real one's is 0.05). */
    private HappyGhast ghast() {
        HappyGhast ghast = world.spawn(new Location(world, 0, 100, 0), HappyGhast.class);
        if (ghast.getAttribute(Attribute.FLYING_SPEED) == null) {
            ghast.registerAttribute(Attribute.FLYING_SPEED);
            ghast.getAttribute(Attribute.FLYING_SPEED).setBaseValue(0.05);
        }
        return ghast;
    }

    private void writeConfig(String text) throws Exception {
        Files.writeString(new File(plugin.getDataFolder(), "config.yml").toPath(), text, StandardCharsets.UTF_8);
        assertNull(plugin.loadSettings());
    }

    @Test
    void defaultsAreSoulSpeedAndThreeLevels() {
        assertEquals(Enchantment.SOUL_SPEED, plugin.settings().enchantment());
        assertEquals(25, plugin.settings().percentFor(1));
        assertEquals(75, plugin.settings().percentFor(3));
        assertEquals(75, plugin.settings().percentFor(7), "levels past the list use the last number");
        assertEquals(0, plugin.settings().percentFor(0));
        assertTrue(plugin.settings().warnings().isEmpty(), plugin.settings().warnings().toString());
    }

    @Test
    void harnessBoostFollowsLevel() {
        HarnessBoost.Boost b = plugin.boost().boostOf(harness(Enchantment.SOUL_SPEED, 2));
        assertEquals(2, b.level());
        assertEquals(50, b.percent());
        assertEquals(0, plugin.boost().boostOf(harness(Enchantment.SOUL_SPEED, 0)).level());
        assertEquals(0, plugin.boost().boostOf(new ItemStack(Material.DIAMOND_BOOTS)).level(), "not a harness");
    }

    @Test
    void ghastWearingHarnessGetsFaster() {
        HappyGhast ghast = ghast();
        var speed = ghast.getAttribute(Attribute.FLYING_SPEED);
        assertNotNull(speed);
        double base = speed.getValue();
        ghast.getEquipment().setItem(EquipmentSlot.BODY, harness(Enchantment.SOUL_SPEED, 3));
        plugin.boost().refresh(ghast);
        assertEquals(base * 1.75, speed.getValue(), 1e-9);
        ghast.getEquipment().setItem(EquipmentSlot.BODY, ItemStack.empty());
        plugin.boost().refresh(ghast);
        assertEquals(base, speed.getValue(), 1e-9);
    }

    @Test
    void reloadRecalculatesLoadedGhasts() throws Exception {
        HappyGhast ghast = ghast();
        double base = ghast.getAttribute(Attribute.FLYING_SPEED).getValue();
        ghast.getEquipment().setItem(EquipmentSlot.BODY, harness(Enchantment.SOUL_SPEED, 1));
        plugin.boost().refresh(ghast);
        writeConfig("speed-boost-percent: [100, 200]\n");
        assertEquals(base * 2, ghast.getAttribute(Attribute.FLYING_SPEED).getValue(), 1e-9);
        plugin.onDisable();
        assertEquals(base, ghast.getAttribute(Attribute.FLYING_SPEED).getValue(), 1e-9, "disable takes the boost off");
    }

    @Test
    void anvilPutsTheEnchantmentOnAHarness() {
        Anvil anvil = anvil(harness(Enchantment.SOUL_SPEED, 0), book(Enchantment.SOUL_SPEED, 2), null);
        ItemStack result = anvil.event.getResult();
        assertNotNull(result);
        assertEquals(2, result.getEnchantmentLevel(Enchantment.SOUL_SPEED));
        int perLevel = Math.max(1, Enchantment.SOUL_SPEED.getAnvilCost() / 2);
        assertEquals(perLevel * 2, anvil.cost.get());
        assertEquals(1, ((Repairable) result.getItemMeta()).getRepairCost());
        assertTrue(plugin.boost().remembered(result).contains("minecraft:soul_speed"));
    }

    @Test
    void anvilCombinesEqualLevels() {
        Anvil anvil = anvil(harness(Enchantment.SOUL_SPEED, 2), harness(Enchantment.SOUL_SPEED, 2), null);
        assertEquals(3, anvil.event.getResult().getEnchantmentLevel(Enchantment.SOUL_SPEED));
        Anvil atMax = anvil(harness(Enchantment.SOUL_SPEED, 3), book(Enchantment.SOUL_SPEED, 3), null);
        assertNull(atMax.event.getResult(), "nothing to add at the maximum level");
    }

    @Test
    void anvilIgnoresOtherBooksAndWhenTurnedOff() throws Exception {
        assertNull(anvil(harness(Enchantment.SOUL_SPEED, 0), book(Enchantment.MENDING, 1), null).event.getResult());
        writeConfig("anvil-enchanting: false\n");
        assertNull(anvil(harness(Enchantment.SOUL_SPEED, 0), book(Enchantment.SOUL_SPEED, 1), null).event.getResult());
    }

    @Test
    void anvilRenamesAndCountsIt() {
        Anvil anvil = anvil(harness(Enchantment.SOUL_SPEED, 0), book(Enchantment.SOUL_SPEED, 1), "Zoomer");
        assertTrue(anvil.event.getResult().getItemMeta().hasCustomName());
        assertEquals(Math.max(1, Enchantment.SOUL_SPEED.getAnvilCost() / 2) + 1, anvil.cost.get());
    }

    @Test
    void oldEnchantmentKeepsWorkingAfterTheSettingChanges() throws Exception {
        ItemStack enchanted = anvil(harness(Enchantment.SOUL_SPEED, 0), book(Enchantment.SOUL_SPEED, 3), null).event.getResult();
        writeConfig("enchantment: minecraft:swift_sneak\n");
        assertEquals(Enchantment.SWIFT_SNEAK, plugin.settings().enchantment());
        HarnessBoost.Boost b = plugin.boost().boostOf(enchanted);
        assertEquals(3, b.level());
        assertEquals(Enchantment.SOUL_SPEED, b.enchantment());
        // A harness that never went through the plugin's anvil doesn't count once the setting changed.
        assertEquals(0, plugin.boost().boostOf(harness(Enchantment.SOUL_SPEED, 3)).level());
        assertEquals(2, plugin.boost().boostOf(harness(Enchantment.SWIFT_SNEAK, 2)).level());
    }

    @Test
    void badValuesFallBackWithWarnings() throws Exception {
        writeConfig("enchantment: minecraft:nope\nspeed-boost-percent: [10, banana]\n");
        assertEquals(Enchantment.SOUL_SPEED, plugin.settings().enchantment());
        assertEquals(Settings.DEFAULT_BOOST, plugin.settings().boostPercent());
        assertEquals(2, plugin.settings().warnings().size());
    }

    @Test
    void moreLevelsThanThree() throws Exception {
        writeConfig("speed-boost-percent: [10, 20, 30, 40, 50]\n");
        assertEquals(50, plugin.boost().boostOf(harness(Enchantment.SOUL_SPEED, 5)).percent());
    }

    private record Anvil(PrepareAnvilEvent event, AtomicInteger cost, AnvilView view, PlayerMock player) {
        /** The player clicks the result slot (as taking it out). */
        void take(ServerMock server) {
            server.getPluginManager().callEvent(new org.bukkit.event.inventory.InventoryClickEvent(view,
                    org.bukkit.event.inventory.InventoryType.SlotType.RESULT, HarnessAnvil.RESULT_SLOT,
                    org.bukkit.event.inventory.ClickType.LEFT, org.bukkit.event.inventory.InventoryAction.PICKUP_ALL));
        }
    }

    @Test
    void takingAnEnchantedHarnessIsCountedOnce() {
        Anvil anvil = anvil(harness(Enchantment.SOUL_SPEED, 0), book(Enchantment.SOUL_SPEED, 3), null);
        anvil.player().setLevel(0);
        anvil.take(server);
        assertEquals(0, plugin.anvil().takeEnchantedCount(), "not enough levels: vanilla keeps the result");
        anvil.player().setLevel(30);
        anvil.take(server);
        anvil.take(server);
        assertEquals(1, plugin.anvil().takeEnchantedCount(), "counted once");
        assertEquals(0, plugin.anvil().takeEnchantedCount(), "reset after each report");
    }

    @Test
    void usageStatsNeverNameTheEnchantment() {
        assertEquals(UsageStats.DEFAULT, UsageStats.kind(Enchantment.SOUL_SPEED));
        assertEquals(UsageStats.VANILLA, UsageStats.kind(Enchantment.SWIFT_SNEAK));
    }

    /** Fire PrepareAnvilEvent for these items (MockBukkit has no anvil view, so a small fake one). */
    private Anvil anvil(ItemStack left, ItemStack right, String renameText) {
        PlayerMock player = server.addPlayer();
        AnvilInventory inventory = (AnvilInventory) server.createInventory(player, InventoryType.ANVIL);
        inventory.setFirstItem(left);
        inventory.setSecondItem(right);
        AtomicInteger cost = new AtomicInteger(-1);
        ItemStack[] result = new ItemStack[1];
        AnvilView view = (AnvilView) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {AnvilView.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPlayer" -> player;
                    case "getTopInventory" -> inventory;
                    case "getRenameText" -> renameText;
                    case "setRepairCost" -> {
                        cost.set((Integer) args[0]);
                        yield null;
                    }
                    case "getRepairCost" -> cost.get();
                    case "getItem" -> (Integer) args[0] == HarnessAnvil.RESULT_SLOT ? result[0] : null;
                    case "convertSlot" -> args[0];
                    case "getType" -> InventoryType.ANVIL;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "FakeAnvilView";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        PrepareAnvilEvent event = new PrepareAnvilEvent(view, null);
        server.getPluginManager().callEvent(event);
        result[0] = event.getResult();
        return new Anvil(event, cost, view, player);
    }
}
