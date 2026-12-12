package com.exigentsol.ghastspeed;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.view.AnvilView;

/**
 * Lets an anvil put the enchantment on a harness: a harness on the left, and on the right an
 * enchanted book with the enchantment, or another harness with it. Vanilla doesn't allow it
 * (harnesses aren't among the items the enchantment supports), so the plugin fills in the
 * result, with vanilla's level rules and experience cost.
 */
final class HarnessAnvil implements Listener {

    static final String PERMISSION = "ghastspeed.enchant";

    /** The anvil's result slot (raw slot number in its view). */
    static final int RESULT_SLOT = 2;

    private final GhastSpeed plugin;
    /** The harness each player's anvil offers right now, so taking it can be counted. */
    private final Map<UUID, ItemStack> offers = new HashMap<>();
    /** Harnesses enchanted (taken out of an anvil) since bStats last asked. */
    private final AtomicInteger enchanted = new AtomicInteger();

    HarnessAnvil(GhastSpeed plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onPrepare(PrepareAnvilEvent event) {
        offers.remove(event.getView().getPlayer().getUniqueId());
        Settings settings = plugin.settings();
        if (!settings.anvilEnchanting() || !event.getView().getPlayer().hasPermission(PERMISSION)) {
            return;
        }
        AnvilInventory inventory = event.getInventory();
        ItemStack left = inventory.getFirstItem();
        ItemStack right = inventory.getSecondItem();
        if (!HarnessBoost.isHarness(left) || right == null || right.isEmpty()) {
            return;
        }
        Enchantment enchantment = settings.enchantment();
        boolean book = right.getType() == Material.ENCHANTED_BOOK;
        int offered;
        if (book && right.getItemMeta() instanceof EnchantmentStorageMeta stored) {
            offered = stored.getStoredEnchantLevel(enchantment);
        } else if (HarnessBoost.isHarness(right)) {
            offered = right.getEnchantmentLevel(enchantment);
        } else {
            return;
        }
        if (offered <= 0) {
            return;
        }
        int current = left.getEnchantmentLevel(enchantment);
        int level = combinedLevel(current, offered, enchantment.getMaxLevel());
        if (level <= current) {
            return; // nothing to add: leave the anvil to vanilla (a rename still works there)
        }
        AnvilView view = event.getView();
        ItemStack result = left.clone();
        result.setAmount(1);
        result.addUnsafeEnchantment(enchantment, level);
        ItemMeta meta = result.getItemMeta();
        plugin.boost().remember(meta, enchantment);
        int leftPenalty = penalty(left);
        int rightPenalty = penalty(right);
        boolean renamed = rename(meta, left, view.getRenameText());
        if (meta instanceof Repairable repairable) {
            repairable.setRepairCost(nextPenalty(leftPenalty, rightPenalty));
        }
        result.setItemMeta(meta);
        event.setResult(result);
        offers.put(event.getView().getPlayer().getUniqueId(), result.clone());
        view.setRepairCost(cost(enchantment.getAnvilCost(), book, level, leftPenalty, rightPenalty, renamed));
    }

    /** Count a harness this plugin enchanted when the player takes it out of the anvil (for bStats). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onTake(InventoryClickEvent event) {
        if (!(event.getView() instanceof AnvilView view) || event.getRawSlot() != RESULT_SLOT
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack mine = offers.get(player.getUniqueId());
        ItemStack taken = event.getCurrentItem();
        if (mine == null || taken == null || !taken.isSimilar(mine)) {
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE && player.getLevel() < view.getRepairCost()) {
            return; // vanilla won't hand it over
        }
        offers.remove(player.getUniqueId());
        enchanted.incrementAndGet();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onClose(InventoryCloseEvent event) {
        offers.remove(event.getPlayer().getUniqueId());
    }

    /** Harnesses enchanted since the last call (bStats asks every 30 minutes). */
    int takeEnchantedCount() {
        return enchanted.getAndSet(0);
    }

    /** Vanilla's rule: two equal levels make the next one (up to the maximum), else the higher one counts. */
    static int combinedLevel(int current, int offered, int maxLevel) {
        if (offered == current) {
            return current < maxLevel ? current + 1 : current;
        }
        return Math.max(current, offered);
    }

    /** Vanilla's experience cost: the enchantment's anvil cost (halved from a book) times the level, plus prior work. */
    static int cost(int anvilCost, boolean fromBook, int level, int leftPenalty, int rightPenalty, boolean renamed) {
        int perLevel = fromBook ? Math.max(1, anvilCost / 2) : anvilCost;
        return Math.max(1, perLevel * level + leftPenalty + rightPenalty + (renamed ? 1 : 0));
    }

    /** The prior-work penalty an item carries into the next anvil job. */
    static int nextPenalty(int leftPenalty, int rightPenalty) {
        return Math.max(leftPenalty, rightPenalty) * 2 + 1;
    }

    private static int penalty(ItemStack item) {
        return item.getItemMeta() instanceof Repairable r && r.hasRepairCost() ? r.getRepairCost() : 0;
    }

    /** Apply the name typed in the anvil, as vanilla would. True if the name changed. */
    private static boolean rename(ItemMeta meta, ItemStack original, String text) {
        if (text == null) {
            return false;
        }
        if (text.isBlank()) {
            if (meta.hasCustomName()) {
                meta.customName(null);
                return true;
            }
            return false;
        }
        // The client sends "" for an untouched name box on an item without a custom name, and the
        // custom name for one with it, so anything else is a new name.
        ItemMeta was = original.getItemMeta();
        String now = was != null && was.hasCustomName()
                ? PlainTextComponentSerializer.plainText().serialize(was.customName()) : null;
        if (text.equals(now)) {
            return false;
        }
        meta.customName(Component.text(text));
        return true;
    }
}
