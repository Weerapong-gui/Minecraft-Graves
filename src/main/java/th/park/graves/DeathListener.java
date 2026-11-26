package th.park.graves;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import th.park.graves.logic.GraveSpot;
import th.park.graves.logic.Spot;

/** On death: inventory items and all XP go into a new grave instead of dropping. */
public final class DeathListener implements Listener {
    private final Graves plugin;

    public DeathListener(Graves plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        World w = p.getWorld();
        if (e.getKeepInventory() || plugin.disabledWorlds().contains(w.getName())) return;

        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        ItemStack[] contents = p.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack it = contents[i];
            if (it == null || it.isEmpty() || it.containsEnchantment(Enchantment.VANISHING_CURSE)) continue;
            if (Papers.graveId(it) != null) continue; // papers of older graves are handed out again on respawn
            items.put(i, it.clone());
        }
        int xp = p.calculateTotalExperiencePoints();
        if (items.isEmpty() && xp <= 0) return;

        Location at = p.getLocation();
        Spot spot = GraveSpot.find((x, y, z) -> kind(w.getBlockAt(x, y, z)), at.getBlockX(), at.getBlockY(), at.getBlockZ(),
            w.getMinHeight(), w.getMaxHeight());
        if (spot == null) {
            p.sendMessage(Component.text("ไม่มีที่วางหลุมศพ ของร่วงตามปกติ", NamedTextColor.RED));
            return;
        }
        // only the items we keep leave the drop list; anything else (crafting grid, cursor, other plugins) drops as usual
        List<ItemStack> kept = new ArrayList<>(items.values());
        for (Iterator<ItemStack> it = e.getDrops().iterator(); it.hasNext(); ) {
            ItemStack d = it.next();
            if (Papers.graveId(d) != null) { it.remove(); continue; }
            for (int i = 0; i < kept.size(); i++) {
                if (kept.get(i).equals(d)) { kept.remove(i); it.remove(); break; }
            }
        }
        e.setDroppedExp(0);
        e.setShouldDropExperience(false);
        e.setKeepLevel(false);
        e.setNewExp(0);
        e.setNewLevel(0);
        e.setNewTotalExp(0);

        Grave g = new Grave(UUID.randomUUID(), p.getUniqueId(), p.getName(), w.getName(), spot.x(), spot.y(), spot.z(),
            spot.support() && needsSupport(w.getBlockAt(spot.x(), spot.y() - 1, spot.z()), w),
            items, xp, System.currentTimeMillis(), plugin.lifetimeMs(), false);
        for (Grave older : plugin.store().of(p.getUniqueId())) {
            older.paperGiven = false;
            plugin.store().save(older);
        }
        GraveBlocks.place(w, g, p.getFacing());
        plugin.store().add(g);
        plugin.holograms().update(g);
        // write the now-empty inventory to disk at once: a crash before the next autosave must not leave the items
        // both in the grave and back in the player's file
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline()) p.saveData(); });
    }

    /** Only lava, air, water or the void floor get a support block; never replace a solid block. */
    private static boolean needsSupport(Block below, World w) {
        if (below.getY() < w.getMinHeight()) return false;
        return below.isLiquid() || below.isEmpty() || below.isReplaceable();
    }

    static GraveSpot.Kind kind(Block b) {
        Material m = b.getType();
        if (m == Material.LAVA) return GraveSpot.Kind.LAVA;
        if (m == Material.WATER || m == Material.BUBBLE_COLUMN || m == Material.SEAGRASS || m == Material.TALL_SEAGRASS
            || m == Material.KELP || m == Material.KELP_PLANT) return GraveSpot.Kind.WATER;
        if (b.getBlockData() instanceof Waterlogged wl && wl.isWaterlogged()) return GraveSpot.Kind.SOLID;
        if (b.isEmpty() || (b.isReplaceable() && !b.isLiquid())) return GraveSpot.Kind.FREE;
        return GraveSpot.Kind.SOLID;
    }
}
