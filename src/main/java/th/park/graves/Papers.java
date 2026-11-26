package th.park.graves;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

/** The "พิกัดหลุมศพ" paper: one per grave, identified by PDC, removed from the owner when the grave ends. */
public final class Papers {
    static final NamespacedKey ID = new NamespacedKey("graves", "id");

    private final GraveStore store;

    public Papers(GraveStore store) { this.store = store; }

    public static ItemStack make(Grave g) {
        ItemStack it = new ItemStack(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_NAME, Component.text("พิกัดหลุมศพ", NamedTextColor.RED));
        it.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
        String when = new SimpleDateFormat("dd/MM HH:mm").format(new Date(g.diedAt));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(List.of(
            line("โลก: " + Names.world(g.world)),
            line("พิกัด: " + g.x + ", " + g.y + ", " + g.z),
            line("ตายเมื่อ " + when),
            line("คลิกขวาเพื่อนำทาง"))));
        it.editPersistentDataContainer(pdc -> pdc.set(ID, PersistentDataType.STRING, g.id.toString()));
        return it;
    }

    private static Component line(String s) {
        return Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }

    /** The grave id on a grave paper, or null. */
    public static UUID graveId(ItemStack it) {
        if (it == null || it.getType() != Material.PAPER) return null;
        String s = it.getPersistentDataContainer().get(ID, PersistentDataType.STRING);
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Gives the owner a paper for each grave they have not got one for yet. */
    public int giveMissing(Player p) {
        int n = 0;
        for (Grave g : store.of(p.getUniqueId())) {
            if (g.paperGiven) continue;
            var left = p.getInventory().addItem(make(g));
            for (ItemStack it : left.values()) p.getWorld().dropItem(p.getLocation(), it);
            g.paperGiven = true;
            store.save(g);
            n++;
        }
        return n;
    }

    /** Removes the owner's paper for this grave now, or when they next join if offline. */
    public void removeFor(UUID owner, UUID graveId) {
        Player p = Bukkit.getPlayer(owner);
        if (p != null) removeFrom(p, graveId);
        else store.addPendingRemoval(owner, graveId);
    }

    public static void removeFrom(Player p, UUID graveId) {
        PlayerInventory inv = p.getInventory();
        ItemStack[] c = inv.getContents();
        for (int i = 0; i < c.length; i++) if (graveId.equals(graveId(c[i]))) inv.setItem(i, null);
        if (graveId.equals(graveId(p.getItemOnCursor()))) p.setItemOnCursor(null);
    }
}
