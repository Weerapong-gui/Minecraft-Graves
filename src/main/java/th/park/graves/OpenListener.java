package th.park.graves;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import th.park.graves.logic.RestorePlan;

/**
 * Hitting a grave opens it at once (also inside spawn protection, where breaking is not allowed): the owner gets every
 * item back in its slot, anyone else gets the items into their inventory; both get the XP.
 */
public final class OpenListener implements Listener {
    private final Graves plugin;

    public OpenListener(Graves plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onHit(PlayerInteractEvent e) {
        if (e.getAction() != Action.LEFT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        Grave g = graveAt(e.getClickedBlock());
        if (g == null) return;
        e.setCancelled(true);
        open(e.getPlayer(), g);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBreak(BlockBreakEvent e) {
        Grave g = graveAt(e.getBlock());
        if (g == null) return;
        e.setCancelled(true);
        e.setDropItems(false);
        open(e.getPlayer(), g);
    }

    private Grave graveAt(Block b) { return plugin.store().at(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()); }

    void open(Player p, Grave found) {
        Grave g = plugin.store().close(found.id);
        if (g == null) return; // someone else opened it this tick
        World w = Bukkit.getWorld(g.world);
        plugin.holograms().remove(g);
        if (w != null) GraveBlocks.remove(w, g, true);
        Location feet = safeDrop(p, g, w);
        boolean owner = p.getUniqueId().equals(g.owner);
        int dropped = 0;
        PlayerInventory inv = p.getInventory();
        if (owner) {
            ItemStack[] now = inv.getContents();
            boolean[] occupied = new boolean[RestorePlan.SLOTS];
            for (int i = 0; i < Math.min(now.length, occupied.length); i++) occupied[i] = now[i] != null && !now[i].isEmpty();
            int[] slots = g.items.keySet().stream().mapToInt(Integer::intValue).toArray();
            RestorePlan plan = RestorePlan.of(occupied, slots);
            for (Map.Entry<Integer, Integer> m : plan.moves().entrySet()) inv.setItem(m.getValue(), g.items.get(m.getKey()));
            for (int s : plan.drops()) { p.getWorld().dropItem(feet, g.items.get(s)); dropped++; }
        } else {
            List<ItemStack> all = new ArrayList<>(g.items.values());
            var left = inv.addItem(all.toArray(new ItemStack[0]));
            for (ItemStack it : left.values()) { p.getWorld().dropItem(feet, it); dropped++; }
        }
        if (g.xp > 0) p.giveExp(g.xp, false);
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_BONE_BLOCK_BREAK, 1f, 0.8f);
        plugin.papers().removeFor(g.owner, g.id);
        plugin.guide().graveClosed(g.id);
        plugin.waypoints().syncOwner(g.owner);
        String extra = dropped > 0 ? " · บางชิ้นร่วงที่เท้าเพราะกระเป๋าเต็ม" : "";
        if (owner) {
            plugin.notices().show(p, Component.text("ได้ของคืนครบแล้ว" + extra, NamedTextColor.GREEN));
        } else {
            plugin.notices().show(p, Component.text("เปิดหลุมศพของ " + g.ownerName + extra, NamedTextColor.YELLOW));
            Player o = Bukkit.getPlayer(g.owner);
            if (o != null) plugin.notices().show(o, Component.text("หลุมศพของคุณถูก " + p.getName() + " เปิด", NamedTextColor.RED));
        }
    }

    /** Where leftovers drop: at the player's feet, or on top of the grave spot if the feet are in lava or the void. */
    private static Location safeDrop(Player p, Grave g, World w) {
        Location l = p.getLocation();
        Block feet = l.getBlock();
        if (l.getY() >= p.getWorld().getMinHeight() && feet.getType() != Material.LAVA) return l;
        return w == null ? l : new Location(w, g.x + 0.5, g.y + 0.1, g.z + 0.5);
    }
}
