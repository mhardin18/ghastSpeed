package com.exigentsol.ghastspeed;

import java.util.Locale;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Crafter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;

/**
 * Lets an anvil plate a harness with horse armor: a harness on the left, horse armor on the right.
 * The harness gets an armor modifier for the body slot, and the game does the rest (damage, the
 * tooltip, saving), so there's nothing to do while a ghast wears it. {@link HarnessAnvil} handles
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
        if (points <= 0 || points == armorOf(harness)) {
            return; // not horse armor, turned off, or it would change nothing
        }
        AnvilView view = event.getView();
        ItemStack result = harness.clone();
        result.setAmount(1);
        ItemMeta meta = result.getItemMeta();
        meta.removeAttributeModifier(Attribute.ARMOR); // new plating replaces the old
        meta.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(modifierKey, points,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.BODY));
        HarnessAnvil.rename(meta, harness, view.getRenameText());
        result.setItemMeta(meta);
        event.setResult(result);
        view.setRepairItemCountCost(1);
        view.setRepairCost(settings.armorCost());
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
        ItemStack dyed = dyed(event.getRecipe(), event.getInventory().getMatrix());
        if (dyed != null) {
            event.getInventory().setResult(dyed);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onCrafter(CrafterCraftEvent event) {
        if (HarnessBoost.isHarness(event.getResult()) && event.getBlock().getState(false) instanceof Crafter crafter) {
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
