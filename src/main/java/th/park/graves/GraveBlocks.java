package th.park.graves;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Rotatable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

/** Places and removes grave blocks, and keeps graves (and their support blocks) safe from the world. */
public final class GraveBlocks implements Listener {
    static final Material GRAVE = Material.SKELETON_SKULL;
    static final Material SUPPORT = Material.COBBLED_DEEPSLATE;

    private final GraveStore store;

    public GraveBlocks(GraveStore store) { this.store = store; }

    public static void place(World w, Grave g, BlockFace facing) {
        if (g.support) w.getBlockAt(g.x, g.y - 1, g.z).setType(SUPPORT, false);
        Block b = w.getBlockAt(g.x, g.y, g.z);
        b.setType(GRAVE, false);
        if (b.getBlockData() instanceof Rotatable r) {
            r.setRotation(facing);
            b.setBlockData(r, false);
        }
    }

    /** Removes the skull, and the support block too when {@code withSupport} and it is still ours. */
    public static void remove(World w, Grave g, boolean withSupport) {
        Block b = w.getBlockAt(g.x, g.y, g.z);
        if (b.getType() == GRAVE) b.setType(Material.AIR);
        if (withSupport && g.support) {
            Block s = w.getBlockAt(g.x, g.y - 1, g.z);
            if (s.getType() == SUPPORT) s.setType(Material.AIR);
        }
    }

    boolean isGrave(Block b) { return store.at(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()) != null; }

    boolean isProtected(Block b) {
        String w = b.getWorld().getName();
        return store.at(w, b.getX(), b.getY(), b.getZ()) != null || store.supportAt(w, b.getX(), b.getY(), b.getZ()) != null;
    }

    private boolean anyProtected(List<Block> blocks) {
        for (Block b : blocks) if (isProtected(b)) return true;
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityExplode(EntityExplodeEvent e) { e.blockList().removeIf(this::isProtected); }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockExplode(BlockExplodeEvent e) { e.blockList().removeIf(this::isProtected); }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent e) {
        if (anyProtected(e.getBlocks()) || isProtected(e.getBlock().getRelative(e.getDirection()))) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent e) { if (anyProtected(e.getBlocks())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent e) { if (isProtected(e.getToBlock())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent e) { if (isProtected(e.getBlock())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityChange(EntityChangeBlockEvent e) { if (isProtected(e.getBlock())) e.setCancelled(true); }

    /** The support block stays while its grave exists (graves themselves are opened by OpenListener). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakSupport(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (!isGrave(b) && isProtected(b)) e.setCancelled(true);
    }
}
