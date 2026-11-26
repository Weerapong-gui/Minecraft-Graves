package th.park.graves;

import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Papers on respawn, paper clean-up on join, right-click guide, locator-bar sync, and /home taking over the bar. */
public final class PlayerListener implements Listener {
    private final Graves plugin;

    public PlayerListener(Graves plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline()) return;
            if (plugin.papers().giveMissing(p) > 0)
                plugin.notices().show(p, Component.text("ของถูกเก็บในหลุมศพ · คลิกขวากระดาษเพื่อนำทาง", NamedTextColor.GOLD));
            plugin.waypoints().sync(p, true);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        for (UUID id : plugin.store().pendingRemoval(p.getUniqueId())) Papers.removeFrom(p, id);
        plugin.store().clearPendingRemoval(p.getUniqueId());
        if (!p.isDead()) plugin.papers().giveMissing(p); // died and left before respawning
        Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline()) plugin.waypoints().sync(p, true); });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline()) plugin.waypoints().sync(p, true); });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        plugin.guide().forget(id);
        plugin.waypoints().forget(id);
        plugin.notices().forget(id);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPaper(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        UUID id = Papers.graveId(e.getItem());
        if (id == null) return;
        e.setCancelled(true); // the paper is for navigating, not for using the block it points at
        Player p = e.getPlayer();
        Grave g = plugin.store().byId(id);
        if (g == null) {
            p.getInventory().setItemInMainHand(null);
            plugin.notices().show(p, Component.text("หลุมศพนี้ไม่อยู่แล้ว", NamedTextColor.GRAY));
            return;
        }
        plugin.guide().toggle(p, g);
    }

    /** /home takes the action bar: the newest request wins. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHome(PlayerCommandPreprocessEvent e) {
        String m = e.getMessage().toLowerCase(java.util.Locale.ROOT);
        if (m.startsWith("/home ") || m.equals("/home") || m.startsWith("/homes:home ")) plugin.guide().stop(e.getPlayer());
    }
}
