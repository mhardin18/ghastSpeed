package com.exigentsol.ghastspeed;

import java.util.Locale;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Crafter;
import org.bukkit.entity.HappyGhast;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;
import org.bukkit.tag.DamageTypeTags;

/**
 * Lets an anvil plate a harness with horse armor: a harness on the left, horse armor on the right.
 * The harness gets an armor modifier for the body slot, and the game does the rest (less damage,
 * the tooltip, saving), except wear: the game only wears body armor on wolves. So the plugin adds
 * wear when a ghast is hit, on the item's own durability. Worn-out plating breaks off; the
 * harness itself stays. {@link HarnessAnvil} handles
 * books and harnesses on the right, never horse armor, so the two never fill in the same result.
 *
 * Also keeps a harness's data when it's dyed: vanilla's recipes make a new, plain harness.
 */
final class HarnessArmor implements Listener {

    private final GhastSpeed plugin;
    private final NamespacedKey modifierKey;

    HarnessArmor(GhastSpeed plugin) {
        this.plugin = plugin;
        this.modifierKey = new NamespacedKey(plugin, "harness_armor");
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onPrepare(PrepareAnvilEvent event) {
        ItemStack harness = event.getInventory().getFirstItem();
        ItemStack plating = event.getInventory().getSecondItem();
        if (!HarnessBoost.isHarness(harness) || plating == null || plating.isEmpty()) {
            return;
        }
        Settings settings = plugin.settings();
        double points = settings.armorPoints().getOrDefault(plating.getType(), 0.0);
        if (points <= 0) {
            return; // not horse armor, or turned off
        }
        int durability = settings.armorDurability().getOrDefault(plating.getType(), 0.0).intValue();
        Damageable old = (Damageable) harness.getItemMeta();
        if (points == armorOf(harness) && !old.hasDamage() && durability == (old.hasMaxDamage() ? old.getMaxDamage() : 0)) {
            return; // it would change nothing
        }
        AnvilView view = event.getView();
        ItemStack result = harness.clone();
        result.setAmount(1);
        Damageable meta = (Damageable) result.getItemMeta();
        meta.removeAttributeModifier(Attribute.ARMOR); // new plating replaces the old
        meta.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(modifierKey, points,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.BODY));
        meta.resetDamage(); // new plating is unworn, so the same horse armor repairs it
        meta.setMaxDamage(durability > 0 ? durability : null);
        HarnessAnvil.rename(meta, harness, view.getRenameText());
        result.setItemMeta(meta);
        event.setResult(result);
        view.setRepairItemCountCost(1);
        view.setRepairCost(settings.armorCost());
    }

    /** A hit that armor protects from wears the plating, as it wears a player's armor. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof HappyGhast ghast) || event.getDamage() <= 0
                || DamageTypeTags.BYPASSES_ARMOR.isTagged(event.getDamageSource().getDamageType())) {
            return;
        }
        ItemStack harness = ghast.getEquipment().getItem(EquipmentSlot.BODY);
        if (!HarnessBoost.isHarness(harness) || armorOf(harness) <= 0) {
            return;
        }
        Damageable meta = (Damageable) harness.getItemMeta();
        if (!meta.hasMaxDamage()) {
            return; // plated while its armor-durability was 0: never wears
        }
        boolean broke = addWear(meta, wear(event.getDamage()));
        ItemStack worn = harness.clone();
        worn.setItemMeta(meta);
        ghast.getEquipment().setItem(EquipmentSlot.BODY, worn, true);
        if (broke) {
            ghast.getWorld().playSound(ghast.getLocation(), Sound.ENTITY_ITEM_BREAK, SoundCategory.NEUTRAL, 1, 1);
        }
    }

    /** Vanilla's wear for a hit: a quarter of the damage, at least 1. */
    static int wear(double damage) {
        return (int) Math.max(1, damage / 4);
    }

    /** Wear a plated harness by this much. True if that wore the plating out: it's taken off, and the harness stays. */
    static boolean addWear(Damageable meta, int wear) {
        int damage = (meta.hasDamage() ? meta.getDamage() : 0) + wear;
        if (damage < meta.getMaxDamage()) {
            meta.setDamage(damage);
            return false;
        }
        meta.removeAttributeModifier(Attribute.ARMOR);
        meta.resetDamage();
        meta.setMaxDamage(null);
        return true;
    }

    /** The armor points on a harness (0 if it isn't plated). */
    static double armorOf(ItemStack harness) {
        ItemMeta meta = harness.getItemMeta();
        if (meta == null || !meta.hasAttributeModifiers()) {
            return 0;
        }
        var modifiers = meta.getAttributeModifiers(Attribute.ARMOR);
        return modifiers == null ? 0 : modifiers.stream().mapToDouble(AttributeModifier::getAmount).sum();
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onPrepareCraft(PrepareItemCraftEvent event) {
        if (event.isRepair() && HarnessBoost.isHarness(event.getInventory().getResult())) {
            event.getInventory().setResult(null); // repairing by crafting makes a plain harness: the plating would be lost
            return;
        }
        ItemStack dyed = dyed(event.getRecipe(), event.getInventory().getMatrix());
        if (dyed != null) {
            event.getInventory().setResult(dyed);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onCrafter(CrafterCraftEvent event) {
        if (!HarnessBoost.isHarness(event.getResult())) {
            return;
        }
        if (event.getRecipe().getKey().equals(NamespacedKey.minecraft("repair_item"))) {
            event.setCancelled(true); // see onPrepareCraft
            return;
        }
        if (event.getBlock().getState(false) instanceof Crafter crafter) {
            ItemStack dyed = dyed(event.getRecipe(), crafter.getInventory().getContents());
            if (dyed != null) {
                event.setResult(dyed);
            }
        }
    }

    /** For one of vanilla's harness dyeing recipes: the harness being dyed, in the new color with all its data. Else null. */
    static ItemStack dyed(Recipe recipe, ItemStack[] ingredients) {
        if (!(recipe instanceof Keyed keyed) || !HarnessBoost.isHarness(recipe.getResult())) {
            return null;
        }
        String name = "dye_" + recipe.getResult().getType().name().toLowerCase(Locale.ROOT);
        if (!keyed.getKey().equals(NamespacedKey.minecraft(name))) {
            return null;
        }
        for (ItemStack item : ingredients) {
            if (HarnessBoost.isHarness(item)) {
                ItemStack out = item.withType(recipe.getResult().getType());
                out.setAmount(1);
                return out;
            }
        }
        return null;
    }
}
