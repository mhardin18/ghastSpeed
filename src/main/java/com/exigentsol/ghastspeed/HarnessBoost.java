package com.exigentsol.ghastspeed;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HappyGhast;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Speeds up a happy ghast whose harness carries the enchantment: a modifier on its flying speed,
 * added when the harness goes on (or the ghast loads) and taken off when the harness does.
 * The modifier is transient (never saved with the ghast), so removing the plugin leaves every
 * ghast at its normal speed.
 */
final class HarnessBoost implements Listener {

    /** The enchantment a harness has and the boost it gives; level 0 and 0% when it gives none. */
    record Boost(Enchantment enchantment, int level, double percent) {
        static final Boost NONE = new Boost(null, 0, 0);
    }

    private final GhastSpeed plugin;
    private final NamespacedKey modifierKey;
    private final NamespacedKey enchantmentsKey;

    HarnessBoost(GhastSpeed plugin) {
        this.plugin = plugin;
        this.modifierKey = new NamespacedKey(plugin, "harness_boost");
        this.enchantmentsKey = new NamespacedKey(plugin, "enchantments");
    }

    static boolean isHarness(ItemStack item) {
        return item != null && !item.isEmpty() && Tag.ITEMS_HARNESSES.isTagged(item.getType());
    }

    /**
     * The boost a harness gives: the highest level of the configured enchantment or of any
     * enchantment the harness was given through this plugin while it was the configured one.
     */
    Boost boostOf(ItemStack harness) {
        if (!isHarness(harness)) {
            return Boost.NONE;
        }
        Settings settings = plugin.settings();
        Boost best = Boost.NONE;
        for (Enchantment e : countedEnchantments(harness, settings.enchantment())) {
            int level = harness.getEnchantmentLevel(e);
            if (level > best.level()) {
                best = new Boost(e, level, settings.percentFor(level));
            }
        }
        return best;
    }

    /** The configured enchantment first, then the ones this harness remembers. */
    private List<Enchantment> countedEnchantments(ItemStack harness, Enchantment configured) {
        List<Enchantment> out = new ArrayList<>();
        out.add(configured);
        for (String key : remembered(harness)) {
            Enchantment e = Settings.enchantment(key);
            if (e != null && !out.contains(e)) {
                out.add(e);
            }
        }
        return out;
    }

    /** The enchantment keys this harness was given through the plugin (stored on the item). */
    Set<String> remembered(ItemStack harness) {
        Set<String> out = new LinkedHashSet<>();
        if (!harness.hasItemMeta()) {
            return out;
        }
        String stored = harness.getItemMeta().getPersistentDataContainer().get(enchantmentsKey, PersistentDataType.STRING);
        if (stored != null) {
            for (String key : stored.split(",")) {
                if (!key.isBlank()) {
                    out.add(key.trim());
                }
            }
        }
        return out;
    }

    /** Mark a harness as given this enchantment by the plugin, so it keeps counting if the setting changes. */
    void remember(ItemMeta meta, Enchantment enchantment) {
        String stored = meta.getPersistentDataContainer().get(enchantmentsKey, PersistentDataType.STRING);
        Set<String> keys = new LinkedHashSet<>();
        if (stored != null && !stored.isBlank()) {
            keys.addAll(List.of(stored.split(",")));
        }
        keys.add(enchantment.getKey().asString());
        meta.getPersistentDataContainer().set(enchantmentsKey, PersistentDataType.STRING, String.join(",", keys));
    }

    /** Give a ghast the boost its harness is worth now (or take it off). */
    void refresh(HappyGhast ghast) {
        AttributeInstance speed = ghast.getAttribute(Attribute.FLYING_SPEED);
        if (speed == null) {
            return;
        }
        EntityEquipment equipment = ghast.getEquipment();
        Boost boost = boostOf(equipment.getItem(EquipmentSlot.BODY));
        AttributeModifier old = speed.getModifier(modifierKey);
        double amount = boost.percent() / 100.0;
        if (old != null && old.getAmount() == amount) {
            return;
        }
        if (old != null) {
            speed.removeModifier(modifierKey);
        }
        if (amount > 0) {
            speed.addTransientModifier(new AttributeModifier(modifierKey, amount, AttributeModifier.Operation.ADD_SCALAR));
        }
        if (plugin.settings().debug()) {
            plugin.getLogger().info((amount > 0 ? "Boost +" + fmt(boost.percent()) + "% (" + boost.enchantment().getKey().asString()
                    + " " + boost.level() + ")" : "No boost") + " for happy ghast " + ghast.getUniqueId() + " at "
                    + ghast.getLocation().getBlockX() + " " + ghast.getLocation().getBlockY() + " "
                    + ghast.getLocation().getBlockZ() + " in " + ghast.getWorld().getName() + ".");
        }
    }

    /** The boost this plugin is giving a ghast right now, in percent. */
    double currentPercent(HappyGhast ghast) {
        AttributeInstance speed = ghast.getAttribute(Attribute.FLYING_SPEED);
        AttributeModifier m = speed == null ? null : speed.getModifier(modifierKey);
        return m == null ? 0 : m.getAmount() * 100;
    }

    /** Every loaded happy ghast, after a reload (settings may have changed what harnesses are worth). */
    void refreshAll() {
        for (World world : plugin.getServer().getWorlds()) {
            for (HappyGhast ghast : world.getEntitiesByClass(HappyGhast.class)) {
                refresh(ghast);
            }
        }
    }

    /** Take the boost off every loaded ghast (the plugin is being disabled). */
    void removeAll() {
        for (World world : plugin.getServer().getWorlds()) {
            for (HappyGhast ghast : world.getEntitiesByClass(HappyGhast.class)) {
                AttributeInstance speed = ghast.getAttribute(Attribute.FLYING_SPEED);
                if (speed != null && speed.getModifier(modifierKey) != null) {
                    speed.removeModifier(modifierKey);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onEquipmentChanged(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof HappyGhast ghast && event.getEquipmentChanges().containsKey(EquipmentSlot.BODY)) {
            refresh(ghast);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onAddToWorld(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof HappyGhast ghast) {
            // Next tick: the entity is fully in the world by then.
            ghast.getScheduler().run(plugin, task -> refresh(ghast), null);
        }
    }

    static String fmt(double percent) {
        return percent == Math.rint(percent) ? Long.toString((long) percent) : String.format(java.util.Locale.ROOT, "%.1f", percent);
    }
}
