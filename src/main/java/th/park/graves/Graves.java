package th.park.graves;

import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import th.park.graves.logic.Clock;

public final class Graves extends JavaPlugin {
    private GraveStore store;
    private Holograms holograms;
    private Notices notices;
    private Papers papers;
    private Guide guide;
    private Waypoints waypoints;
    private Set<String> disabledWorlds;
    private long lifetimeMs;
    private long lastTick;
    private int saveCounter;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        lifetimeMs = Math.max(1, getConfig().getLong("minutes", 30)) * 60_000L;
        disabledWorlds = new HashSet<>(getConfig().getStringList("disabled-worlds"));
        store = new GraveStore(getDataFolder(), getLogger());
        store.load();
        holograms = new Holograms();
        notices = new Notices();
        papers = new Papers(store);
        guide = new Guide(this, store, notices, Math.max(3, getConfig().getInt("guide-seconds", 30)));
        waypoints = new Waypoints(store);
        var pm = getServer().getPluginManager();
        pm.registerEvents(new DeathListener(this), this);
        pm.registerEvents(new OpenListener(this), this);
        pm.registerEvents(new GraveBlocks(store), this);
        pm.registerEvents(new PlayerListener(this), this);
        guide.start();
        lastTick = System.nanoTime();
        getServer().getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (store != null) store.saveAll();
        if (holograms != null) holograms.removeAll();
    }

    /** Every second of server uptime: count graves down, refresh holograms, warn owners, expire, save now and then. */
    private void tick() {
        long now = System.nanoTime();
        long elapsed = Math.min(60_000, Math.max(0, (now - lastTick) / 1_000_000));
        lastTick = now;
        for (Grave g : store.all()) {
            long before = g.remainingMs;
            g.remainingMs = Clock.tick(before, elapsed);
            Player owner = Bukkit.getPlayer(g.owner);
            if (owner != null) {
                if (Clock.crossed(before, g.remainingMs, 600_000))
                    notices.show(owner, Component.text("หลุมศพเหลือเวลา 10 นาที", NamedTextColor.GOLD));
                else if (Clock.crossed(before, g.remainingMs, 60_000))
                    notices.show(owner, Component.text("หลุมศพเหลือเวลา 1 นาที!", NamedTextColor.RED));
            }
            if (g.remainingMs <= 0) expire(g);
            else {
                World w = Bukkit.getWorld(g.world);
                if (w != null && w.isChunkLoaded(g.x >> 4, g.z >> 4)) GraveBlocks.ensure(w, g, getLogger());
                holograms.update(g);
            }
        }
        if (++saveCounter >= 30) { saveCounter = 0; store.saveAll(); }
    }

    /** Time is up: everything drops on the spot like a normal death (on the support block when there is one). */
    void expire(Grave found) {
        World w = Bukkit.getWorld(found.world);
        if (w == null) return; // world not loaded: keep the grave until it is
        Grave g = store.close(found.id);
        if (g == null) return;
        w.getChunkAt(g.x >> 4, g.z >> 4); // loads it if needed so the drops really land
        holograms.remove(g);
        GraveBlocks.remove(w, g, false); // keep the support so nothing falls into lava or the void
        GraveBlocks.supportIfOpen(w, g); // e.g. a grave whose support was lost: put one under the drops now
        Location at = new Location(w, g.x + 0.5, g.y + 0.1, g.z + 0.5);
        for (ItemStack it : g.items.values()) dropStill(at, it);
        if (g.xp > 0) w.spawn(at, ExperienceOrb.class, o -> o.setExperience(g.xp));
        papers.removeFor(g.owner, g.id);
        guide.graveClosed(g.id);
        waypoints.syncOwner(g.owner);
        Player owner = Bukkit.getPlayer(g.owner);
        if (owner != null)
            notices.show(owner, Component.text("หลุมศพหมดเวลา ของร่วงที่ " + g.x + ", " + g.y + ", " + g.z, NamedTextColor.RED));
    }

    /** Drops an item exactly at {@code at} without the usual random push, so it stays on a 1x1 support block. */
    static void dropStill(Location at, ItemStack it) {
        at.getWorld().dropItem(at, it, e -> e.setVelocity(new org.bukkit.util.Vector()));
    }

    public GraveStore store() { return store; }
    public Holograms holograms() { return holograms; }
    public Notices notices() { return notices; }
    public Papers papers() { return papers; }
    public Guide guide() { return guide; }
    public Waypoints waypoints() { return waypoints; }
    public Set<String> disabledWorlds() { return disabledWorlds; }
    public long lifetimeMs() { return lifetimeMs; }
}
