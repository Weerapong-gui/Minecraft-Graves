package th.park.graves.logic;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RestorePlanTest {
    static boolean[] occ(int... slots) {
        boolean[] o = new boolean[41];
        for (int s : slots) o[s] = true;
        return o;
    }

    @Test void emptyInventoryKeepsSlots() {
        RestorePlan p = RestorePlan.of(occ(), new int[] {0, 5, 36, 40});
        assertEquals(Map.of(0, 0, 5, 5, 36, 36, 40, 40), p.moves());
        assertTrue(p.drops().isEmpty());
    }

    @Test void takenSlotGoesToFirstFreeStorage() {
        assertEquals(Map.of(5, 0), RestorePlan.of(occ(5), new int[] {5}).moves());
    }

    @Test void takenArmourGoesToStorage() {
        assertEquals(Map.of(39, 0), RestorePlan.of(occ(39), new int[] {39}).moves());
    }

    @Test void fullInventoryDropsRest() {
        boolean[] all = new boolean[41];
        java.util.Arrays.fill(all, true);
        RestorePlan p = RestorePlan.of(all, new int[] {3, 7});
        assertTrue(p.moves().isEmpty());
        assertEquals(List.of(3, 7), p.drops());
    }

    @Test void neverTwoItemsInOneSlot() {
        boolean[] o = new boolean[41];
        java.util.Arrays.fill(o, true);
        o[2] = false;
        RestorePlan p = RestorePlan.of(o, new int[] {0, 1});
        assertEquals(1, p.moves().size());
        assertEquals(2, (int) p.moves().values().iterator().next());
        assertEquals(1, p.drops().size());
    }

    @Test void ownSlotWinsOverEarlierDisplacedItem() {
        // slot 0 is taken, grave has 0 and 1: item 0 must not steal slot 1 from item 1
        RestorePlan p = RestorePlan.of(occ(0), new int[] {0, 1});
        assertEquals(1, (int) p.moves().get(1));
        assertNotEquals(1, (int) p.moves().get(0));
    }
}
