package th.park.graves.logic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where each grave item goes when its owner opens the grave. Slots follow PlayerInventory.getContents():
 * 0-35 storage (0-8 hotbar), 36-39 armour, 40 off hand. Own slot if free, else the first free storage slot, else drop.
 */
public record RestorePlan(Map<Integer, Integer> moves, List<Integer> drops) {
    public static final int SLOTS = 41;
    private static final int STORAGE = 36;

    public static RestorePlan of(boolean[] occupied, int[] graveSlots) {
        boolean[] taken = occupied.clone();
        Map<Integer, Integer> moves = new LinkedHashMap<>();
        List<Integer> displaced = new ArrayList<>();
        // own slots first, so an item that lost its slot never takes another item's own slot
        for (int s : graveSlots) {
            if (s >= 0 && s < SLOTS && !taken[s]) { moves.put(s, s); taken[s] = true; }
            else displaced.add(s);
        }
        List<Integer> drops = new ArrayList<>();
        for (int s : displaced) {
            int free = -1;
            for (int i = 0; i < STORAGE; i++) if (!taken[i]) { free = i; break; }
            if (free < 0) { drops.add(s); continue; }
            moves.put(s, free);
            taken[free] = true;
        }
        return new RestorePlan(moves, drops);
    }
}
