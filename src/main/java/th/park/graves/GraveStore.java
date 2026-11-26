package th.park.graves;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

/**
 * Graves in memory plus one YAML file per grave, written atomically on every change, so a crash or restart
 * never loses a grave. {@link #close} deletes the file before handing the grave out: a grave is paid out once.
 */
public final class GraveStore {
    private final File dir;
    private final File pendingFile;
    private final Logger log;
    private final Map<UUID, Grave> byId = new LinkedHashMap<>();
    private final Map<String, Grave> byBlock = new HashMap<>();
    private final Map<String, Grave> bySupport = new HashMap<>();
    /** owner -> grave ids whose papers must be removed when the owner is next online. */
    private final Map<UUID, Set<UUID>> pending = new HashMap<>();

    public GraveStore(File dataFolder, Logger log) {
        this.dir = new File(dataFolder, "graves");
        this.pendingFile = new File(dataFolder, "pending-removals.yml");
        this.log = log;
    }

    public void load() {
        dir.mkdirs();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files != null) for (File f : files) {
            try {
                index(read(YamlConfiguration.loadConfiguration(f)));
            } catch (RuntimeException e) {
                log.severe("could not read grave " + f.getName() + " (kept on disk): " + e);
            }
        }
        YamlConfiguration p = YamlConfiguration.loadConfiguration(pendingFile);
        for (String owner : p.getKeys(false)) {
            Set<UUID> ids = new HashSet<>();
            for (String s : p.getStringList(owner)) ids.add(UUID.fromString(s));
            pending.put(UUID.fromString(owner), ids);
        }
        log.info("loaded " + byId.size() + " graves");
    }

    public void add(Grave g) {
        index(g);
        save(g);
    }

    private void index(Grave g) {
        byId.put(g.id, g);
        byBlock.put(g.key(), g);
        if (g.support) bySupport.put(g.supportKey(), g);
    }

    public Grave byId(UUID id) { return byId.get(id); }

    public Grave at(String world, int x, int y, int z) { return byBlock.get(Grave.key(world, x, y, z)); }

    public Grave supportAt(String world, int x, int y, int z) { return bySupport.get(Grave.key(world, x, y, z)); }

    public Collection<Grave> all() { return List.copyOf(byId.values()); }

    public List<Grave> of(UUID owner) {
        List<Grave> out = new ArrayList<>();
        for (Grave g : byId.values()) if (g.owner.equals(owner)) out.add(g);
        return out;
    }

    /** Removes the grave (memory and disk) and returns it; null if it was already closed. */
    public Grave close(UUID id) {
        Grave g = byId.remove(id);
        if (g == null) return null;
        byBlock.remove(g.key());
        if (g.support) bySupport.remove(g.supportKey());
        File f = file(g.id);
        if (f.exists() && !f.delete()) log.warning("could not delete " + f);
        return g;
    }

    public void save(Grave g) {
        if (!byId.containsKey(g.id)) return; // closed meanwhile: never resurrect it
        YamlConfiguration y = new YamlConfiguration();
        y.set("id", g.id.toString());
        y.set("owner", g.owner.toString());
        y.set("owner-name", g.ownerName);
        y.set("world", g.world);
        y.set("x", g.x);
        y.set("y", g.y);
        y.set("z", g.z);
        y.set("support", g.support);
        y.set("xp", g.xp);
        y.set("died-at", g.diedAt);
        y.set("remaining-ms", g.remainingMs);
        y.set("paper-given", g.paperGiven);
        for (var e : g.items.entrySet())
            y.set("items." + e.getKey(), Base64.getEncoder().encodeToString(e.getValue().serializeAsBytes()));
        write(y, file(g.id));
    }

    public void saveAll() { for (Grave g : byId.values()) save(g); }

    private static Grave read(YamlConfiguration y) {
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        ConfigurationSection sec = y.getConfigurationSection("items");
        if (sec != null) for (String k : sec.getKeys(false))
            items.put(Integer.parseInt(k), ItemStack.deserializeBytes(Base64.getDecoder().decode(sec.getString(k))));
        return new Grave(UUID.fromString(y.getString("id")), UUID.fromString(y.getString("owner")),
            y.getString("owner-name", "?"), y.getString("world"), y.getInt("x"), y.getInt("y"), y.getInt("z"),
            y.getBoolean("support"), items, y.getInt("xp"), y.getLong("died-at"), y.getLong("remaining-ms"),
            y.getBoolean("paper-given"));
    }

    // ---- papers to remove from offline owners ----

    public Set<UUID> pendingRemoval(UUID owner) { return Set.copyOf(pending.getOrDefault(owner, Set.of())); }

    public void addPendingRemoval(UUID owner, UUID graveId) {
        pending.computeIfAbsent(owner, k -> new HashSet<>()).add(graveId);
        savePending();
    }

    public void clearPendingRemoval(UUID owner) {
        if (pending.remove(owner) != null) savePending();
    }

    private void savePending() {
        YamlConfiguration y = new YamlConfiguration();
        for (var e : pending.entrySet()) y.set(e.getKey().toString(), e.getValue().stream().map(UUID::toString).toList());
        write(y, pendingFile);
    }

    private File file(UUID id) { return new File(dir, id + ".yml"); }

    private void write(YamlConfiguration y, File target) {
        File tmp = new File(target.getPath() + ".tmp");
        try {
            target.getParentFile().mkdirs();
            y.save(tmp);
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            log.severe("could not save " + target + ": " + e);
        }
    }
}
